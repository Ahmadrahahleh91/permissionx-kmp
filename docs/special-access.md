# Special access

Settings-gated adapters include overlay, write settings, exact alarms, staged background location,
all files, unknown app installs, notification policy, usage access, notification listener,
full-screen intent, and battery optimization exemption.

They are not runtime permissions. A controller opens only a resolvable documented Settings intent
and rechecks the real adapter on `ON_RESUME`. An unresolved intent returns an unavailable result;
it never crashes. Policy-restricted entries such as all-files and battery exemptions remain the
consumer's Play-policy responsibility.
