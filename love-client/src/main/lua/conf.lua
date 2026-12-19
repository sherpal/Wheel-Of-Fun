-- What the client prints also goes to client.log, in the save directory (see there)
require("console_log")

function love.conf(t)
  t.identity = "wheel-of-fun"
  -- (for its HTTPS module, see http_worker.lua)
  t.version = "12.0"
  t.window.title = "Wheel of Fun"
  t.window.width = 1200
  t.window.height = 800
  -- F11 makes it fullscreen
  t.window.resizable = true
  t.window.minwidth = 1000
  t.window.minheight = 700
end
