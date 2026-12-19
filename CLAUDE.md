# Claude Development Notes

What the library does on every platform lives in the canon: [`CANON.md`](CANON.md) and `canon/*.md`. Read the specs that cover an area before changing it, and change a behaviour in the canon first, then the tests on each platform, then the code. [CONTRIBUTING.md](CONTRIBUTING.md#the-canon) has the steps, and `yarn canon:check` holds the canon to the tests.

Domain vocabulary lives in [`GLOSSARY.md`](GLOSSARY.md) — the glossary for terms used across the codebase. Follow it when naming things, and run `yarn vocab-check` after editing it. Architectural decisions, when recorded, live as ADRs in [`docs/adr/`](docs/adr/).

## Building

### Codegen (Nitrogen)

Run the forked Nitrogen codegen (located in `/codegen`):

```bash
yarn codegen
```

### Android

Compile Kotlin without building the app:

```bash
yarn android:types
```

## Testing

The local equivalents of what `.github/workflows/test.yml` runs:

```bash
yarn test                          # vitest
yarn types                         # tsc --noEmit
yarn ci:lint                       # oxlint, type-aware
yarn ci:format                     # oxfmt --check
yarn ios:test                      # Swift tests
yarn android:test                  # Kotlin unit tests
yarn vocab-check                   # glossary format
yarn canon:check                   # the canon against the tests
```

`yarn ios:test` passes `--disable-sandbox`: SwiftPM shells out to `sandbox-exec` to compile the manifest, which fails with `sandbox_apply: Operation not permitted` when the calling shell is already sandboxed. CI runners are unsandboxed, so the workflow calls plain `swift test`.

### Testing hooks

Hooks are tested with `@testing-library/react` and `react-dom` under vitest — no Jest, and not `@testing-library/react-native`. The library exports no components, so react-dom is a valid host and costs a few devDependencies instead of a second test runner plus `@react-native/jest-preset`.

Revisit this the day the package exports something that renders RN primitives — react-dom cannot host those, and RNTL means Jest.

Two things to know before writing one:

- Start the file with `/** @vitest-environment happy-dom */`, detached by a blank line so the import sort cannot pull it off line 1. Without it the file runs in node and every render fails on `document is not defined`.
- `'react-native'` is aliased to `src/test-utils/reactNativeStub.ts` in `vitest.config.ts`, because `react-native/index.js` is Flow-typed and Rollup cannot parse it. Extend the stub when a test needs more of the RN surface.

Emitters are module-level singletons created at import, so their `eventCount` and any log store outlive an individual test. Reset the mocks in `beforeEach` or pin a baseline — `features/sleepTimer.test.ts` and `utils/useDebug.test.ts` show both.

The tests that pin the render-vs-effect re-read (`utils/useNativeUpdatedValue.test.ts`, `utils/useNativeValueRefreshedBy.test.ts`, `features/sleepTimer.test.ts`) guard a bug that already shipped once; they fail if the effect stops re-reading the getter after an event lands between render and subscription.

## Breaking Changes Policy

This is an **alpha product** - we do not care about breaking changes. Feel free to make any necessary API changes to improve the codebase.

## Architecture

- Built on **Nitro Modules**, so most native calls can be synchronous.
- For user facing callbacks always work with a param object

## Nitro

### Documentation

`.claude/nitro/` is a copy of Nitro's docs taken at Nitro 0.30.0. `package.json` pins the Nitro version the library builds against, and [nitro.margelo.com](https://nitro.margelo.com) documents that version; where the copy and the site differ, the site is right. How callbacks cross the boundary (reference counting, which ones become `Promise<T>`, `Sync<T>`) is in [callbacks.md](.claude/nitro/types/callbacks.md).

- [what-is-nitro.md](.claude/nitro/what-is-nitro.md) - Introduction and core concepts
- [hybrid-objects.md](.claude/nitro/hybrid-objects.md) - Core HybridObject interface patterns and constraints
- [sync-vs-async.md](.claude/nitro/sync-vs-async.md) - When to use synchronous vs asynchronous calls
- [performance-tips.md](.claude/nitro/performance-tips.md) - Optimization best practices for Nitro modules
- [nitrogen.md](.claude/nitro/nitrogen.md) - Code generation tool usage and configuration
- [how-to-build-a-nitro-module.md](.claude/nitro/how-to-build-a-nitro-module.md) - Step-by-step module creation guide
- [types/](.claude/nitro/types/) - Complete TypeScript type reference for native interfaces
  - [typing-system.md](.claude/nitro/types/typing-system.md) - Complete type mapping table (JS ↔ C++/Swift/Kotlin) and type safety rules
  - [primitives.md](.claude/nitro/types/primitives.md) - number/boolean/bigint → double/bool/int64_t with zero overhead
  - [strings.md](.claude/nitro/types/strings.md) - UTF-8 string handling across platforms
  - [arrays.md](.claude/nitro/types/arrays.md) - T[] → std::vector/Array with Kotlin PrimitiveArray optimizations
  - [custom-structs.md](.claude/nitro/types/custom-structs.md) - interface → native struct (eagerly converted, fully type-safe)
  - [custom-enums.md](.claude/nitro/types/custom-enums.md) - TypeScript enum vs union types with compile-time hash optimization
  - [custom-types.md](.claude/nitro/types/custom-types.md) - JSIConverter<T> for extending type system with custom C++ types
  - [optionals.md](.claude/nitro/types/optionals.md) - T? → std::optional/Swift?/Kotlin? with boxing considerations
  - [variants.md](.claude/nitro/types/variants.md) - A | B | C → std::variant with runtime overhead (avoid if possible)
  - [callbacks.md](.claude/nitro/types/callbacks.md) - Functions with reference counting, events, sync vs async callbacks
  - [promises.md](.claude/nitro/types/promises.md) - Promise<T> for async operations with thread switching
  - [dates.md](.claude/nitro/types/dates.md) - Date → time_point/Date/Instant with millisecond precision
  - [array-buffers.md](.claude/nitro/types/array-buffers.md) - Zero-copy binary data with ownership and threading considerations
  - [typed-maps.md](.claude/nitro/types/typed-maps.md) - Record<string, T> → Map/Dictionary (avoid: use arrays or structs instead)
  - [untyped-maps.md](.claude/nitro/types/untyped-maps.md) - AnyMap for JSON-like data (avoid: use typed structs instead)
  - [tuples.md](.claude/nitro/types/tuples.md) - [A, B, C] → fixed-size compile-time known types (efficient vs variants)
  - [hybrid-objects.md](.claude/nitro/types/hybrid-objects.md) - Passing HybridObject instances for interface-level abstraction
- [configuration-nitro-json.md](.claude/nitro/configuration-nitro-json.md) - Project configuration options
- [errors.md](.claude/nitro/errors.md) - Common error patterns and solutions
