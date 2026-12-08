# Reproduce independently

Use a separate checkout at each exact SHA in `run-metadata.json`; do not reset a dirty checkout. Requires JDK21, Maven3.9, PostgreSQL16 binaries, JavaFX21 modules/natives on Windows. `<pg16>`, `<fx-modules>` and `<fx-native>` are local paths. No real SMTP/Gemini configuration is needed. Each JDBC runner creates/stops its own temporary cluster.

Build each source head first:

```powershell
mvn -B -P release package dependency:copy-dependencies -DoutputDirectory=target/dependency
cmd /c scripts\compile.bat
```

#216 on33dae3e:

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check CodeA -WithUi -UiOnly -JavaFxModules <fx-modules> -JavaFxNative <fx-native>
./scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check Completion -WithUi -UiOnly -JavaFxModules <fx-modules> -JavaFxNative <fx-native>
```

#220 on94653f2:

```powershell
$env:PGOPTIONS='-c client_min_messages=warning'
./scripts/verify-release-preflight.ps1 -PostgresBin <pg16> -SkipBuild
./docs/ai-evidence/member1_24127014/review-216-220-221-2026-12-08/pr-220/stale-certs-repro.ps1
```

The repro script is evidence added on the integration branch, not part of source head94653f2; copy it from this evidence directory into the review checkout before invocation. Its marker is synthetic. A fresh output preflight passes; reused output retains an unexpected store. See `pr-220/observed-output.txt` for containment/junction observations, not actual secret exfiltration.

#221 on7fdae32:

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check RetryOffline
```

Two first local runs failed in registration before scenarios. Third run used external `jcmd <pid> Thread.dump_to_file -format=json <file>` on the four starting JVMs; fourth used the normal command above. Both latter runs passed6. Startup dumps do not diagnose the earlier failures. Logs remain separate; no source/timeout/assertion was changed to produce the PASS runs.

Integrated runtime7a47181 (#222) uses the same Maven/compile commands, followed by UiUnification/CodeA with `-WithUi -UiOnly` and the same FX parameters, then ArchitectureCheck/ReleaseArtifactCheck. See integration logs for actual final results. #221 is intentionally absent there until blocked E2EE dependencies pass review; do not run its old test expecting it to compile on the partial integration.
