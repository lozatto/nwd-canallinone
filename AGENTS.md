# AGENTS.md — Guia de Trabalho para IAs (Gemini, Claude, Codex, etc.)

Este arquivo documenta exatamente como trabalhamos neste repositório para que qualquer assistente de IA consiga continuar o desenvolvimento com segurança e sem quebrar o protocolo do carro.

---

## 1. Regra de Ouro: 100% Java (NUNCA editar `.smali` à mão)

- Toda alteração de lógica deve ser feita exclusivamente nos arquivos `.java` em:
  - `rea_source/sources/com/nwd/can/service/impl/carcase/honda/raise/` (`CanManager.java`, `CanProtocalUtil.java`)
  - `rea_source/sources/com/nwd/can/service/impl/manager/nwd/` (`CanSourceManager.java`, `MediaSessionWatcher.java`, `CanMonitorLogger.java`)
- O pipeline transforma esses `.java` em `.class` → `.dex` (`d8`) → `.smali` (`apktool d`) → injeta no `work_apk/` → empacota e assina.

---

## 2. Alvo Ativo e Mapeamento de DEX

- **Veículo:** Honda Civic 2012–2015 High (`carversion_honda_civic_2012_14_h`)
- **Caixinha CAN:** Raise (`RAISE_2E`, `38400` bps)
- **Classe ativa** (confirmada em `work_apk/res/xml/config_factory_carbands_info.xml`):
  - `com.nwd.can.service.impl.carcase.honda.raise.CanManager`
- **Distribuição nos DEXs do `work_apk/`:**
  - `classes.dex` (`work_apk/smali/com/nwd/can/service/impl/carcase/honda/raise/`) ← `CanManager*`, `CanProtocalUtil*`
  - `classes2.dex` (`work_apk/smali_classes2/com/nwd/can/service/impl/manager/nwd/`) ← `CanSourceManager*`, `MediaSessionWatcher*`, `CanMonitorLogger*`
- **Importante:** Antes de copiar novos `.smali`, remova os `.smali` antigos com o mesmo prefixo (`CanManager.smali`, `CanManager$*.smali`, etc.) para não sobrar classe anônima órfã (`$17`, `$18`, etc.), mas **nunca** apague classes de terceiros na mesma pasta (como `ProtocalConst.smali`).

---

## 3. Protocolo Honda Civic `RAISE_2E` — Fatos Verificados

Não assuma comportamento de outros perfis (`honda/binary`, `honda/simple`, etc.) sem checar:

1. **ID3 / i-MID (`0xCB`):**
   - `type=1`: ASCII (usado em Caller ID / BT Phone, terminador `0x0F`).
   - `type=2` (título), `type=3` (álbum), `type=4` (artista), `type=5` (`"   "`): encoding `UnicodeLittleUnmarked` (UTF-16LE), **máximo 30 bytes** (15 caracteres) para preservar o terminador `0x00 0x00` no buffer de 33 bytes.
   - Sequência correta de envio: `type=2` → `300 ms` → `type=3` → `300 ms` → `type=4` → `300 ms` → `type=5 ("   ")` **uma única vez** por mudança de faixa/metadado. **Nunca** crie loop periódico (como 8000 ms), pois causa flicker na i-MID.
2. **BT Music (`i == 21`, `SOURCE_BT_AUDIO`):**
   - Deve enviar `0xC0 0x0B 0x30` (`(11, 48)` em `isSpecial`, `(6)` caso contrário).
   - **Nunca** envie `requestMediaInfo` (`0xC3`) nem `requestID3Setting` (`0xCB`) quando a fonte for `21` — a caixinha Raise trava/congela se receber `0xC3`/`0xCB` em modo `0B 30`.
   - `MediaSessionWatcher.dispatchMediaInfo` deve retornar imediatamente se `sm.mSourceId == 21` ou `-125`.
3. **Rádio (`i == 4`):**
   - `onCanSourceChange(4)` envia `(1, 1)` (`0xC0 0x01 0x01`) apenas quando realmente entrou no Rádio (`mLastSource != 4`).
   - `requestRadioSetting` envia `0xC2`.
   - **Nunca** envie `requestBtStatusSetting` (`0xC3 0x04 ...`) para estados BT ociosos (`0`, `1`, `5`) se `mLastSource != -125`; isso derruba a estação do Rádio para `0` ao acordar a central.
4. **AUX e CD/DVD:**
   - AUX (`7`, `20`, `26`) → `(7, 48)` (ou `(3)`).
   - CD/DVD (`1`, `18`) → `(2, 16)` (ou `(2)`).
5. **Relógio e Data (`0xC6`):**
   - `0xC6 0x50` sincroniza Hora/Minuto/Segundo.
   - `0xC6 0x51` no `honda/raise/CanProtocalUtil.java` é `mLock_RemoteWindowControl_cb`, **não** comando de data. A i-MID do Civic 2012–2015 High não possui comando de data nesse protocolo.

---

## 4. Regras de Compilação (`javac` / `d8` / `apktool` / `apksigner`)

- **Limite de 64K no `classes.dex`:** ele tem ~65.527 referências de método (sobram ~9). Cada método, classe anônima, `Runnable`/interface novos em `honda/raise` (ou chamadas novas dele para outros métodos) somam no `classes.dex`; passar de 65.536 quebra o `apktool b` com `Unsigned short value out of range: 65536`. Coloque lógica nova em `CanSourceManager`/`MediaSessionWatcher`/`CanMonitorLogger` (`classes2.dex`, ~41K livres), reaproveite o `mHandler` (novo `case` em vez de `Runnable`) e acessores únicos (ex.: `CanMonitorLogger.fyt(int)`).
- Sempre passe **`-J-Xss8m`** no `javac` (o código descompilado tem métodos grandes que estouram a stack padrão).
- Sempre passe **`-sourcepath "stubs;rea_source\sources"`** com `stubs` **primeiro**, evitando que o `javac` puxe arquivos quebrados do dump completo do JADX.
- Filtre apenas os `.class` pertencentes às classes alvo (`CanMonitorLogger`, `CanProtocalUtil`/`CanManager` **só de `honda/raise`**, `CanSourceManager`, `MediaSessionWatcher`, `AbsCanProtocalUtil`, `HWCanProtocal5AA5`, `honda_civic_crv/hiworld/CanProtocalUtil` e suas `$*.class`) antes de rodar `d8 --min-api 21`. `AbsCanProtocalUtil` vai para `smali/com/nwd/can/service/abs/` (classes.dex) e `HWCanProtocal5AA5` para `smali_classes2/com/nwd/can/service/protocal/hiworld/`. O `scripts/build.sh` já faz isso; o bloco PowerShell abaixo ainda cobre só as 5 classes originais.
- Sempre faça `zipalign -f -p 4`, assine com `apksigner sign` e confirme `apksigner verify -v` com exit code `0`.
- **Assinatura: somente v1 (JAR) + v2**, com `tools/platform.pk8` + `tools/platform.x509.pem` (o APK original também é v1+v2). Passe sempre `--v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled false --v4-signing-enabled false`: sem isso o `apksigner` liga o v3 por padrão e o v4 gera um `.idsig`. A verificação deve mostrar `v1: true`, `v2: true`, `v3: false`.
- **Permissão obrigatória no manifesto:** `android.permission.MEDIA_CONTENT_CONTROL` (o `MediaSessionWatcher` usa `getActiveSessions(null)`). O APK original **não** a declara; um `work_apk/` decodificado do zero fica sem ela e o Spotify/YouTube deixam de aparecer. `scripts/build.sh` injeta a permissão quando falta; no fluxo manual em PowerShell, confirme que `work_apk\AndroidManifest.xml` a contém.

```powershell
$ErrorActionPreference = 'Stop'
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$bt = "$sdk\build-tools\36.0.0"
$androidJar = "$sdk\platforms\android-37.0\android.jar"
$apktool = (Get-ChildItem "tools\apktool*.jar" | Select-Object -First 1).FullName

Remove-Item -Recurse -Force build_out, build_dex, build_smali -ErrorAction SilentlyContinue
Remove-Item -Force dex_only.zip, unsigned.apk, aligned.apk -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force build_out, build_dex, build_smali | Out-Null

$sources = @(
    "rea_source\sources\com\nwd\can\service\impl\manager\nwd\CanMonitorLogger.java",
    "rea_source\sources\com\nwd\can\service\impl\manager\nwd\CanSourceManager.java",
    "rea_source\sources\com\nwd\can\service\impl\manager\nwd\MediaSessionWatcher.java",
    "rea_source\sources\com\nwd\can\service\impl\carcase\honda\raise\CanProtocalUtil.java",
    "rea_source\sources\com\nwd\can\service\impl\carcase\honda\raise\CanManager.java"
)

& javac -J-Xss8m -source 1.8 -target 1.8 -encoding UTF-8 -bootclasspath $androidJar -classpath "libs\*;stubs;rea_source\sources" -sourcepath "stubs;rea_source\sources" -d build_out @sources
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

$keepPrefixes = @('CanMonitorLogger', 'CanProtocalUtil', 'CanManager', 'CanSourceManager', 'MediaSessionWatcher')
$kept = Get-ChildItem -Recurse -Path build_out -Filter '*.class' | Where-Object {
    $base = [System.IO.Path]::GetFileNameWithoutExtension($_.Name)
    $keepPrefixes | Where-Object { $base -eq $_ -or $base.StartsWith("$_`$") }
}
$keptPaths = $kept | ForEach-Object { $_.FullName }

& "$bt\d8.bat" --min-api 21 --output build_dex $keptPaths
Compress-Archive -Path build_dex\classes.dex -DestinationPath dex_only.zip -Force
& java -jar $apktool d -f -r dex_only.zip -o build_smali

$raiseDst = "work_apk\smali\com\nwd\can\service\impl\carcase\honda\raise"
$nwdDst   = "work_apk\smali_classes2\com\nwd\can\service\impl\manager\nwd"
foreach ($name in @('CanManager', 'CanProtocalUtil')) {
    Remove-Item -Force "$raiseDst\$name.smali", "$raiseDst\$name`$*.smali" -ErrorAction SilentlyContinue
}
foreach ($name in @('CanMonitorLogger', 'CanSourceManager', 'MediaSessionWatcher')) {
    Remove-Item -Force "$nwdDst\$name.smali", "$nwdDst\$name`$*.smali" -ErrorAction SilentlyContinue
}
Copy-Item -Force "build_smali\smali\com\nwd\can\service\impl\carcase\honda\raise\*" $raiseDst
Copy-Item -Force "build_smali\smali\com\nwd\can\service\impl\manager\nwd\*" $nwdDst

New-Item -ItemType Directory -Force APK_PATCHED | Out-Null
& java -jar $apktool b work_apk -o unsigned.apk
& "$bt\zipalign.exe" -f -p 4 unsigned.apk aligned.apk
& "$bt\apksigner.bat" sign --key tools\platform.pk8 --cert tools\platform.x509.pem --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled false --v4-signing-enabled false --out APK_PATCHED\CanAllInOne.apk aligned.apk
& "$bt\apksigner.bat" verify -v APK_PATCHED\CanAllInOne.apk
```

---

## 5. Depuração em Campo (`can_monitor.log`)

- Os logs reais do carro são gravados em `Download/can_monitor.log` na central Android via `CanMonitorLogger.log(tag, msg)`.
- Tags principais:
  - `SRC` / `APP_SRC` / `APP_START` / `POWER` — mudanças de fonte, `appId` e energia MCU
  - `TX_SRC`, `TX_RADIO`, `TX_MEDIA`, `TX_ID3`, `TX_BT`, `TX_TIME` — frames enviados para a caixinha CAN
  - `MEDIA` / `MEDIA_SKIP` — metadados capturados pelo `MediaSessionWatcher`
  - `RX` / `ERR_RX` — frames recebidos da caixinha CAN e eventuais exceções de parsing
- **Tela de teste "CAN Teste"** (ícone próprio no launcher): `CanMonitorLogger$TestActivity` envia frames crus (`CMD dados…`, texto entre aspas = ASCII) pelo **perfil ativo** (`AbsCanFactory.mCanManager`: o protocolo dele monta cabeçalho/tamanho/checksum), então funciona com Raise (`2E`) e Hiworld (`5A A5`); mostra perfil/protocolo, botões prontos para cada protocolo e o fim do `can_monitor.log` (log `TEST sent …`). A activity é injetada no manifesto pelo `scripts/build.sh`. Use-a para testar comandos novos antes de programá-los.
- **Log para qualquer caixinha:** `CanMonitorLogger.frame(tag, bytes)` deduplica por tipo de frame (Raise: `[1]/[3]`; Hiworld: `[3]/[4]`). RX Raise vem do `honda/raise/CanManager.receive`; RX Hiworld de `HWCanProtocal5AA5.checkCompleteProtocal`; TX de perfis não-Raise de `AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox`.
- **Caixinha Hiworld (HDF3.20) — perfil que funciona no carro: Civic 2012–2015 → High (15)** (`honda_civic_crv/hiworld`: init `2D 02 0B`, `E6` estado/volume, `E1 86`). Data na i-MID só via frame `CB` (adicionado em `requestSetTimeInfo`). O perfil HDF3 (`honda/hiworld`) não acende rádio/volume na i-MID.
- **Caixinha Hiworld (HDF3.20), perfil HDF3:** usa o código original da NWD em `honda/hiworld` (perfil Civic 2012–2015 horizontal HDF3 High, `carTypeCmd 0x1F`), que **não** tem as correções do Raise. i-MID por texto: `E1 [modo] + 12 ASCII` (rádio = banda+1, USB `0D`, BT `85`, volume `20` "VOL nn"), títulos `E2/E3/E4` (32 bytes), navegação `94` (19 bytes).
- Nunca adicione logs em caminhos de alta frequência sem deduplicação (ex.: callbacks repetidos do Spotify), pois `CanMonitorLogger` faz I/O síncrono e pode travar a main thread.

---

## 6. Release no GitHub (padrão: toda alteração que entra no APK gera uma release)

Depois de **commitar e dar push** de qualquer mudança que afete o APK:

```bash
scripts/release.sh "nota curta do que mudou"        # pré-release (padrão)
scripts/release.sh "nota curta" --stable             # só quando validado no carro
```

- Preparo único: `scripts/prepare-workapk.sh` decodifica `APK_ORIGINAL/CanAllInOne.apk` em `work_apk/` (recusa sobrescrever). Depois `scripts/build.sh` faz o resto.
- `scripts/build.sh` gera o APK a partir dos `.java` commitados, numa **cópia temporária** de `work_apk/`, e grava em `dist/` (ignorado pelo Git). Não toca em `work_apk/`, `APK_PATCHED/` nem `APK_ORIGINAL/`.
- `scripts/release.sh` exige `gh auth login`, árvore limpa e `HEAD` já enviado (`origin/main`). Tag: `v<AAAA.MM.DD>-<sha curto>`. Anexa o APK e o `.sha256`, e lista os commits desde a release anterior.
- Releases saem como **pré-release** por padrão: nada é considerado validado no carro até teste físico. Não declare uma release como estável sem esse teste.
- Nunca publique `tools/`, chaves `*.pk8`/`*.pem` ou `work_apk/`. Só o APK assinado e o `.sha256`.
- Os sources dos 5 arquivos agora são versionados, mas o `.gitignore` (linha 31) ainda ignora o resto de `rea_source/.../service/`; arquivos **novos** nessa pasta precisam de `git add -f`.
- **GitHub Actions:** `.github/workflows/build-apk.yml` faz o mesmo. **Todo push na `main`** compila e, se passar, publica uma pré-release (também há *Run workflow* manual). Build com falha não publica nada. Usa `scripts/ci-prepare.sh`, que baixa o apktool, grava a chave a partir dos secrets `PLATFORM_PK8_B64`/`PLATFORM_X509_B64`, baixa o APK original de `STOCK_APK_URL` (conferido por `scripts/stock-apk.sha256`) e decodifica `work_apk/`. Detalhes de configuração no README.
- O `.gitignore` usa `/tools/` (ancorado): a regra solta `tools/` escondia `stubs/com/android/tools/`. Não desancore.
- O APK original usado pelo CI fica na **release em rascunho privada `stock-apk`** do próprio repositório (secret `STOCK_APK_URL` = URL da API do asset). Nunca publique esse rascunho; o `release.sh` o ignora (`--exclude-drafts`).
