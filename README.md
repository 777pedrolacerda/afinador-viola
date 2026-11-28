# Afinador Viola

Aplicativo Android para afinação de violão em tempo real. O processamento é feito no dispositivo, sem conexão com a internet, transmissão ou armazenamento de áudio.

## Como usar

1. Abra o app, toque em **Iniciar escuta** e permita o uso do microfone.
2. Toque uma corda por vez. Use **Automático** para identificar a nota cromática mais próxima ou selecione uma corda para afinar em relação à nota alvo.
3. Aperte a corda se estiver grave e afrouxe se estiver aguda. O app indica **Afinado** dentro de ±5 cents.

O modo manual usa Lá4 = 440 Hz como referência. Da 6ª à 1ª, as cordas são Mi2, Lá2, Ré3, Sol3, Si3 e Mi4. O medidor vai de −50 a +50 cents. A leitura numérica mostra o desvio real mesmo fora da escala.

## Desenvolvimento

Abra o projeto no Android Studio ou use o Gradle Wrapper com JDK 17 e Android SDK 35. O app roda no Android 6.0 (API 23) ou posterior com microfone.

```sh
./gradlew :dsp:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

- `app` contém a interface em Jetpack Compose e a captura com `AudioRecord`. A captura é liberada ao pausar a escuta ou sair do primeiro plano.
- `dsp` contém o detector YIN, a estabilização da leitura, o mapeamento de notas e os testes JVM. O detector descarta sinais muito fracos ou sem periodicidade suficiente.

O workflow **Android Debug** executa os testes, o lint e a compilação. O APK fica nos [artifacts da execução](https://github.com/777pedrolacerda/afinador-viola/actions/workflows/android.yml) com o nome `afinador-viola-debug`. O caminho local é `app/build/outputs/apk/debug/app-debug.apk`.
