local typedefs = require "kong.db.schema.typedefs"
return {
  name = "delegated-session",
  fields = {
    { consumer = typedefs.no_consumer },
    { protocols = typedefs.protocols_http },
    { config = { type = "record", fields = {
      { mode = { type = "string", required = true, one_of = {"auth", "public", "protected"} } },
    } } },
  },
}
