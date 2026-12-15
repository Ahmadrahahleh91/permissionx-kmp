# Location

`Permission.Location(Approximate)` maps to coarse location. `Precise` requests coarse and
fine together, because Android can grant only approximate access. A precise request with only
coarse access reports `Limited(ApproximateLocation)`.

Background location is requested with `Permission.Location(..., background = true)`. The manager
inserts and requests the matching foreground location first. API 29 then uses the runtime path;
API 30+ offers the appropriate Settings flow after foreground access is satisfied. Even on API 29,
foreground and background use separate native requests. A denied foreground stage makes the
background result identify foreground in `blockedBy` and does not recommend Settings prematurely.
