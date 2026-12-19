-- A one-shot HTTP server on 127.0.0.1 (LuaSocket), where the browser comes back after signing in
-- with OAuth ("loopback" redirection of desktop apps). It never blocks the main thread: poll it
-- every now and then.
--
--   local listener, err = loopback.listen()  -- on a port that the system chooses (listener.port)
--   local target = listener:poll(page)  -- nil, or the target of a request (e.g. "/?code=..."),
--                                        -- which was answered with the HTML page
--   listener:close()
local socket = require("socket")

local M = {}

function M.listen()
  local server, err = socket.bind("127.0.0.1", 0)
  if not server then return nil, tostring(err) end
  server:settimeout(0)
  local _, port = server:getsockname()
  local listener = { port = port }

  function listener:poll(page)
    local client = server:accept()
    if not client then return nil end
    -- the browser sends its request at once
    client:settimeout(2)
    local requestLine = client:receive("*l")
    repeat
      local header = client:receive("*l")
    until not header or header == ""
    client:send("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: " .. #page ..
      "\r\nConnection: close\r\n\r\n" .. page)
    client:close()
    return requestLine and requestLine:match("^%u+ (%S+)") or ""
  end

  function listener:close()
    server:close()
  end

  return listener, ""
end

return M
