-- Files that the user gives, from anywhere on the computer (not LÖVE's directories): chosen with the
-- system's dialog (LÖVE 12's love.window.showFileDialog), or dropped on the window (love.filedropped).
--
--   files.choose(title, "JSON", "json", function(path, contents, error) ... end)
--   local contents, error = files.readDropped(file)
local M = {}

-- The contents of a file of the operating system, or nil and the error.
local function read(path)
  local file, err = io.open(path, "rb")
  if not file then return nil, tostring(err) end
  local contents = file:read("*a")
  file:close()
  return contents
end

-- Asks for a file to open (with these extensions, separated by semicolons). Once it is chosen and
-- read, calls `callback(path, contents, "")`; with an error, `callback("", "", error)`; when the user
-- cancels, `callback("", "", "")`.
function M.choose(title, filterName, extensions, callback)
  local ok, err = pcall(love.window.showFileDialog, "openfile", function(paths, _, dialogError)
    if dialogError and dialogError ~= "" then return callback("", "", tostring(dialogError)) end
    local path = paths and paths[1]
    if not path then return callback("", "", "") end
    local contents, readError = read(path)
    callback(path, contents or "", readError or "")
  end, { title = title, filters = { [filterName] = extensions } })
  if not ok then callback("", "", tostring(err)) end
end

-- The contents of a file dropped on the window (a DroppedFile), or nil and the error.
function M.readDropped(file)
  local ok, err = file:open("r")
  if not ok then return nil, tostring(err) end
  local contents = file:read()
  file:close()
  return contents
end

return M
