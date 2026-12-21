local http = require "resty.http"
local json = require "cjson.safe"
local plugin = { PRIORITY = 800, VERSION = "1.0.0" }

local function secret(name)
  local file = assert(io.open("/run/secrets/" .. name, "r"))
  local value = file:read("*l")
  file:close()
  assert(value and #value >= 32 and not value:find("%s"), "Invalid " .. name)
  return value
end

local internal, gateway
function plugin:init_worker()
  internal = secret("internal_key")
  gateway = secret("gateway_key")
  assert(internal ~= gateway, "Use distinct keys")
end

local function deny(status)
  return kong.response.exit(status, {message = "Gateway session check failed"})
end

function plugin:access(conf)
  local upstream = kong.service.request
  for _, name in ipairs({"Authorization", "X-Service-Key", "X-Gateway-Key",
                         "X-User-Id", "X-User-Roles", "X-Forwarded-User"}) do
    upstream.clear_header(name)
  end
  if conf.mode == "auth" then return end

  local token = ngx.var.cookie_auth_session_id
  local flow = ngx.var.cookie_AUTH_FLOW
  local csrf = kong.request.get_header("X-CSRF-TOKEN")
  upstream.clear_header("Cookie")
  upstream.clear_header("X-CSRF-TOKEN")
  if conf.mode == "public" then return end
  if not internal or not gateway or internal == gateway then return deny(503) end
  if not token or not token:match("^[%w_.%-]+$") then return deny(401) end

  local method = kong.request.get_method()
  local read = method == "GET" or method == "HEAD"
  local headers = {Authorization = "Bearer " .. token, ["X-Service-Key"] = internal}
  if not read then
    if not csrf or not flow or not flow:match("^[%w_+/=%-]+$") then return deny(403) end
    headers.Cookie = "AUTH_FLOW=" .. flow
    headers["X-CSRF-TOKEN"] = csrf
    headers["Content-Length"] = "0"
  end
  local client = http.new()
  client:set_timeouts(1000, 1000, 4000)
  local res = client:request_uri("http://host.docker.internal:9000/internal/session",
      {method = read and "GET" or "POST", headers = headers})
  if not res then return deny(503) end
  if res.status == 401 or res.status == 403 then return deny(res.status) end
  if res.status ~= 200 then return deny(503) end
  local id = json.decode(res.body or "")
  if type(id) ~= "table" or type(id.userId) ~= "string" or #id.userId ~= 36
      or not id.userId:match("^%x+%-%x+%-%x+%-%x+%-%x+$")
      or type(id.roles) ~= "table" or type(id.expiry) ~= "number"
      or id.expiry <= ngx.now() * 1000 then return deny(503) end
  for _, role in ipairs(id.roles) do
    if type(role) ~= "string" or not role:match("^[%w_%-]+$") then return deny(503) end
  end
  upstream.set_header("X-Gateway-Key", gateway)
  upstream.set_header("X-User-Id", id.userId)
  upstream.set_header("X-User-Roles", table.concat(id.roles, ","))
end

return plugin
