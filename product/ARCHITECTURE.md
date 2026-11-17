# <Tool name> — architecture

How the tool will work, for whoever builds it. Product behaviour is in `SPEC.md`; reasons
for each choice are in `DECISIONS.md`. Everything here is a plan — verify each item marked
**Verify** before building on it.

## Overview
```
LP3 tool (Compose, Light SDK)
 ├─ <Data> ────────► <Service or SDK API>
 ├─ <Data> ────────► <Service or SDK API>
 └─ Storage ───────► <Room / DataStore / fileShare> via lightContext
```
<Keys, accounts and servers involved, if any. Network etiquette, e.g. a descriptive
User-Agent that never names the user.>

## `lighttool.toml`
```toml
id = "io.github.elwindewitte.<tool>"
label = "<Tool name>"
permissions = [<only what's needed>]
capabilities = [<only what's needed>]
```

## <Data source or subsystem>
<!-- One section per external service or SDK area: endpoints or entry points, the exact
parameters or calls the spec needs, what comes back, limits, and the source you read it from
with the date. Mark anything not yet tried with **Verify**. -->

## Storage
<What's stored where, what's the source of truth, what's derived and safe to delete, what's
backed up.>

## Risks (settle early)
<!-- Things that could change the plan. Each gets a spike in an early milestone. -->
1. **<Risk>.** <Why it matters, how to test it, the fallback.>
