-- Create: Engine Engineer. Draws an engine's firing order: the sequence, the cylinders lighting up in turn where they sit
-- on the crank, and where in the 720 degree cycle each firing falls. See "help firingorder".

local TYPE = "create_engines_engine"
-- Real seconds one engine cycle is slowed down to, so that the gaps between firings can be seen
local CYCLE_SECONDS = 3

local BANK_ORDER = {
  "west", "north", "down-west", "down-north", "up-west", "up-north", "up", "rotor",
  "up-east", "up-south", "east", "south", "down-east", "down-south", "down",
}
local BANK_SHORT = { up = "U", down = "D", north = "N", south = "S", east = "E", west = "W", rotor = "R" }

local once, wanted = false, nil
for _, arg in ipairs({ ... }) do
  if arg == "once" then once = true else wanted = arg end
end

local engine
if wanted then
  if peripheral.hasType(wanted, TYPE) then engine = peripheral.wrap(wanted) end
else
  engine = peripheral.find(TYPE)
end
if not engine then
  printError("No engine found. Put the computer, or a wired modem, against a crankshaft, cylinder or cylinder head.")
  return
end

local monitor = peripheral.find("monitor")
if monitor then monitor.setTextScale(0.5) end
local screen = monitor or term.current()
local width, height = screen.getSize()
local page = window.create(screen, 1, 1, width, height)
local colour = page.isColour()

local function paint(text, fore, back)
  if colour then
    page.setTextColour(fore or colours.white)
    page.setBackgroundColour(back or colours.black)
  end
  page.write(text)
end

local function short(bank)
  local word = ""
  for part in bank:gmatch("[^-]+") do word = word .. (BANK_SHORT[part] or "?") end
  return word
end

-- The rows of the drawing (a crank and a bank each) and the cylinder at each throw of them
local function layout(steps)
  local rows, found, throws, lines, digits = {}, {}, 0, 1, 1
  local order = {}
  for i, bank in ipairs(BANK_ORDER) do order[bank] = i end
  for _, step in ipairs(steps) do
    local key = step.line .. " " .. step.bank
    if not found[key] then
      found[key] = { line = step.line, bank = step.bank, cells = {} }
      rows[#rows + 1] = found[key]
    end
    found[key].cells[step["throw"]] = step
    throws = math.max(throws, step["throw"])
    lines = math.max(lines, step.line)
    digits = math.max(digits, #tostring(step.cylinder))
  end
  table.sort(rows, function(a, b)
    if a.line ~= b.line then return a.line < b.line end
    return (order[a.bank] or 0) < (order[b.bank] or 0)
  end)
  return rows, throws, lines, digits
end

-- The steps firing together with steps[first]
local function together(steps, first)
  local set, last = {}, first
  while steps[last] and steps[last].angle - steps[first].angle < 1 do
    set[steps[last].cylinder] = true
    last = last + 1
  end
  return set, last
end

-- The first row below what was last drawn, where the shell's prompt goes when the program ends
local below = 1

local function draw(steps, lit, at, rpm)
  page.setVisible(false)
  if colour then page.setBackgroundColour(colours.black) end
  page.clear()
  local y = 1
  local function line()
    page.setCursorPos(1, y)
    y = y + 1
  end

  line()
  local speed = math.floor(math.abs(rpm) + 0.5) .. " rpm"
  local title = "Firing order  " .. speed
  paint(#title <= width and title or speed, colours.orange)

  -- The sequence, wrapped, with what is firing picked out
  line()
  local x = 1
  for i, step in ipairs(steps) do
    local text = (i > 1 and "-" or "") .. step.cylinder
    if x + #text - 1 > width then
      line()
      x = 1
    end
    if i > 1 then paint("-") end
    if lit[step.cylinder] and step.angle - at >= 0 and step.angle - at < 1 then
      paint(tostring(step.cylinder), colours.black, colours.yellow)
    else
      paint(tostring(step.cylinder), step.fired and colours.white or colours.red)
    end
    x = x + #text
  end
  y = y + 1

  -- The engine, each crank running left to right from throw 1
  local rows, throws, lines, digits = layout(steps)
  local label = lines > 1 and 4 or 3
  local cell = digits + 2
  local across = math.max(1, math.floor((width - label) / cell))
  local dead = false
  for from = 1, throws, across do
    for _, row in ipairs(rows) do
      line()
      local name = (lines > 1 and row.line or "") .. short(row.bank)
      paint(name .. string.rep(" ", label - #name), colours.lightGrey)
      for throw = from, math.min(throws, from + across - 1) do
        local step = row.cells[throw]
        if not step then
          paint(string.rep(" ", cell))
        else
          local number = tostring(step.cylinder)
          number = string.rep(" ", digits - #number) .. number
          dead = dead or not step.fired
          if lit[step.cylinder] then
            paint("[" .. number .. "]", colours.black, step.fired and colours.yellow or colours.red)
          elseif step.fired then
            paint(" " .. number .. " ", colours.white, colours.grey)
          else
            paint("x" .. number .. " ", colours.red)
          end
        end
      end
    end
    y = y + 1
  end

  -- The cycle from 0 to 720 degrees
  local marks = {}
  for _, step in ipairs(steps) do
    local mark = math.floor(step.angle / 720 * width) + 1
    marks[mark] = marks[mark] or (step.angle - at >= 0 and step.angle - at < 1 and "#" or "|")
  end
  line()
  for i = 1, width do
    paint(marks[i] or "-", marks[i] == "#" and colours.yellow or colours.lightGrey)
  end
  line()
  paint("0" .. string.rep(" ", math.max(1, width - 4)) .. "720", colours.lightGrey)
  if dead then
    line()
    paint("x: not firing", colours.red)
  end
  below = y
  page.setVisible(true)
end

local function say(text)
  page.setVisible(false)
  if colour then page.setBackgroundColour(colours.black) end
  page.clear()
  page.setCursorPos(1, 1)
  paint(text:sub(1, width), colours.orange)
  below = 2
  page.setVisible(true)
end

-- Waits, and says whether q was pressed
local function quitting(seconds)
  local timer = os.startTimer(seconds)
  while true do
    local event, value = os.pullEvent()
    if event == "char" and value == "q" then return true end
    if event == "timer" and value == timer then return false end
  end
end

while true do
  local steps = engine.getFiringOrder()
  if not steps or #steps == 0 then
    say(steps and "No cylinder is timed" or "No built engine here")
    if once or quitting(1) then break end
  elseif once then
    draw(steps, {}, -1, engine.getRpm() or 0)
    break
  else
    local rpm = engine.getRpm() or 0
    local first, stop = 1, false
    while steps[first] and not stop do
      local lit, following = together(steps, first)
      local at = steps[first].angle
      draw(steps, lit, at, rpm)
      local upto = steps[following] and steps[following].angle or steps[1].angle + 720
      stop = quitting(math.max(0.05, (upto - at) / 720 * CYCLE_SECONDS))
      first = following
    end
    if stop then break end
  end
end

-- Leave the shell's prompt under the drawing
if not monitor then
  if colour then
    term.setTextColour(colours.white)
    term.setBackgroundColour(colours.black)
  end
  term.setCursorPos(1, math.min(below, height))
  if below > height then print() end
end
