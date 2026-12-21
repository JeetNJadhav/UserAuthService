-- Isolated Kong handler contract tests. Run from gateway with lua test.lua.
local status, sent, csrf, method = 200, nil, "csrf", "POST"
local identity = {userId="12345678-1234-1234-1234-123456789012",roles={"ROLE_USER"},expiry=2000}
package.loaded["resty.http"] = {new=function() return {
  set_timeouts=function() end,
  request_uri=function(_,url,options)
    assert(url=="http://host.docker.internal:9000/internal/session")
    sent=options
    if status then return {status=status,body="mock"} end
  end
} end}
package.loaded["cjson.safe"] = {decode=function() return identity end}
ngx={var={cookie_auth_session_id="test.jwt.value",cookie_AUTH_FLOW="flow"}, now=function() return 1 end}
local headers={["X-User-Roles"]="ROLE_ADMIN",Cookie="test",Authorization="test"}
kong={service={request={
  clear_header=function(k) headers[k]=nil end,
  set_header=function(k,v) headers[k]=v end}},
  response={exit=function(s) return s end},
  request={get_method=function() return method end,get_header=function() return csrf end}}
local p=dofile("delegated-session/handler.lua")
local open=io.open
io.open=function(name) return {read=function() return name:rep(3) end,close=function() end} end
p:init_worker()
io.open=open
local function run() return p:access({mode="protected"}) end
assert(not run() and sent.method=="POST" and sent.headers.Cookie=="AUTH_FLOW=flow")
assert(sent.headers.Authorization=="Bearer test.jwt.value" and sent.headers["X-CSRF-TOKEN"]=="csrf")
assert(headers["X-User-Roles"]=="ROLE_USER" and not headers.Cookie and not headers.Authorization)
csrf=nil
assert(run()==403)
method="GET"
assert(not run() and sent.method=="GET" and not sent.headers.Cookie)
status=401
assert(run()==401)
status=403
assert(run()==403)
status=nil
assert(run()==503)
status=200
identity.expiry=1
assert(run()==503)
ngx.var.cookie_auth_session_id=nil
assert(run()==401)
assert(not p:access({mode="public"}) and not headers["X-Gateway-Key"])
print("Handler checks passed")
