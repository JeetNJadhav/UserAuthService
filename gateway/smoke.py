"""Run against a local test account with ROLE_USER. No real order or payment."""
import json
from getpass import getpass
from http.client import HTTPConnection
from http.cookies import SimpleCookie

cookies = {}
def check(path, expected, data=None, headers=None, port=8000):
    h = {"Content-Type":"application/json", **(headers or {})}
    if port == 8000:
        h["Cookie"] = "; ".join(f"{k}={v}" for k,v in cookies.items())
    conn = HTTPConnection("localhost", port, timeout=12)
    conn.request("GET" if data is None else "POST", path,
                 None if data is None else json.dumps(data), h)
    res = conn.getresponse()
    body = res.read()
    for key, value in res.getheaders():
        if key.lower() == "set-cookie":
            for name, item in SimpleCookie(value).items():
                cookies[name] = item.value
    conn.close()
    print(port, path, res.status)
    if res.status != expected:
        raise SystemExit(f"Expected {expected}")
    return body

lookup = "/products/by-ids"
fake = {"X-User-Roles":"ROLE_ADMIN","X-User-Id":"00000000-0000-0000-0000-000000000001"}
check("/internal/session",404)
check(lookup,401,[],fake,9001)
check(lookup,401,[],fake)
check("/users/me",401)
csrf = {"X-CSRF-TOKEN":json.loads(check("/auth/csrf",200))["token"]}
check("/auth/login",200,{"emailId":input("Test email: "),"password":getpass()},csrf)
old = cookies["auth_session_id"]
check("/users/me",200)
check(lookup,403,[])
check(lookup,403,[],{"X-CSRF-TOKEN":"invalid"})
check(lookup,200,[],csrf)
check("/products",403,[],{**csrf,**fake})
check("/auth/logout",204,{},csrf)
cookies["auth_session_id"] = old
check(lookup,401,[],csrf)
