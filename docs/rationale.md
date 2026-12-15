# Rationale and denial recovery

`PermissionStatus.Denied.nextAction` is one of `Request`, `ShowRationale`, `OpenSettings`, or
`None`. It is based on fresh platform state plus minimal request history and is never named
"permanently denied."

The expected runtime flow is:

```text
first feature action → Android dialog
denial → Denied(ShowRationale) when Android recommends explanation
next feature action → PermissionPrompt.Rationale
continue → Android dialog again
blocked denial → Denied(OpenSettings)
next feature action → PermissionPrompt.SettingsRequired
return from Settings → fresh state check
```

`PermissionPrompt(state)` renders this state automatically. Applications may provide feature-owned
copy or replace the Material3 renderer completely.

## Explain before the first request

Set `showRationaleBeforeRequest = true` in `PermissionPromptConfiguration` to show
`PermissionPrompt.RationaleBeforeRequest` before each requestable runtime batch, including the
first request. The default remains `false`; Android-recommended rationale after denial still
appears with either setting.

Pass `rationaleBeforeTitle` and `rationaleBeforeDescription` for the default prompt, or provide
`rationaleBeforeContent` for a complete custom UI. Supply a specific explanation of why the feature
needs access.
Confirmation launches that batch once; dismissal ends the active request with `completed = false`
and does not record a native permission attempt. The single-permission callback reports the current
permission status. Requests for already satisfied permissions finish without a prompt, and
Settings-gated access keeps the Settings prompt.

Within a stage, first-time and retry permissions share one explanation and runtime batch when this
option is enabled. Foreground/background stages remain separate. The option is saved with active
and queued requests across recreation; callbacks are not saved. Repeated requests coalesce only
when their owner, permission sets, and explanation option match.
