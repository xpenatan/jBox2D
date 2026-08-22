# Box2D 3.1.1 binding coverage

The binding contract targets the official Box2D `v3.1.1` tag. The source pin is
`box2dSource = "3.1.1"` in `gradle/libs.versions.toml`; `v3.2.0` APIs are not part
of this contract.

The 3.1.1 public headers contain 422 `B2_API` entry points. The C++ facade used
by `box2d.idl` references 409 of them. The remaining 13 are deliberate boundary
exclusions rather than stale bindings:

| Excluded entry points | Reason |
| --- | --- |
| `b2World_SetUserData`, `b2World_GetUserData`, `b2Body_SetUserData`, `b2Body_GetUserData`, `b2Shape_SetUserData`, `b2Shape_GetUserData`, `b2Joint_SetUserData`, `b2Joint_GetUserData` | These expose untyped `void*` storage. A Java object or native address cannot be given portable ownership and lifetime semantics across JNI, FFM, TeaVM-C, and WebAssembly. Applications should keep Java-side maps keyed by the stable Box2D IDs instead. |
| `b2SetAllocator`, `b2SetAssertFcn` | These install process-global low-level callbacks and require native allocation/assert behavior that WebIDL cannot safely model across all runtimes. |
| `b2World_SetFrictionCallback`, `b2World_SetRestitutionCallback` | Box2D intentionally gives these callbacks no world/user context and may call them from worker threads. A generated Java instance callback cannot be routed or kept alive safely when multiple worlds and runtimes are involved. |
| `b2InternalAssertFcn` | This is an internal assertion implementation hidden from Box2D's documented API (`//! @cond`), not an application-facing operation. |

Public header-only `B2_INLINE` math helpers are not independent native entry
points and are therefore outside the exported-function count. They can be added
as Java/C++ convenience methods when useful without changing the 3.1.1 ABI.

## Validation

Regenerate and compile every generated Java backend:

```text
./gradlew :box2d:builder:jParser_generate --rerun-tasks
./gradlew :box2d:core:compileJava :box2d:shared:jni:compileJava :box2d:shared:c:compileJava :box2d:desktop:ffm:compileJava :box2d:web:wasm:compileJava --rerun-tasks
```

On Windows, build the native facade through all available desktop code paths
and run the JNI integration suite:

```text
./gradlew :box2d:builder:jParser_build_windows64_jni :box2d:builder:jParser_build_windows64_ffm :box2d:builder:jParser_build_windows64_teavm_c --rerun-tasks
./gradlew :box2d:desktop:jni:test --rerun-tasks
```
