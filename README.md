<!-- coderabbit-ai-generated:v1 -->

# South Park Launcher para Android

Launcher experimental baseado no [Winlator](https://github.com/brunodev85/winlator-app), revisão `f8a211ce7fd776de9a2642b45d166016876eaa86`. Não contém o jogo.

## Uso

1. Instale o APK em um aparelho Android ARM64 (Android 8 ou superior). Aguarde a primeira instalação dos arquivos do ambiente.
2. Toque em **Selecionar pasta do jogo** e escolha uma instalação de PC completa, com `SouthPark_TFBW.exe` na raiz. Os arquivos são copiados para o armazenamento do aplicativo; é necessário espaço livre suficiente.
3. Toque em **Jogar** para tentar abrir o executável no ambiente Winlator integrado. Use **Configurações do Winlator** para ajustar o ambiente se necessário.

<!-- coderabbit-ai-generated:v1 -->

<!-- coderabbit-ai-generated-section:v1:b165c442d54c3dfcac0d9f5cd0009a6ab96f4ff230c255bbd0fabd9f0f1a8fd4 -->

O jogo e sua compatibilidade com esse ambiente, serviços de autenticação e aparelhos específicos não foram testados. A inicialização e a jogabilidade não são garantidas. Cada nova importação ocupa espaço adicional; cópias antigas permanecem no armazenamento privado. Desinstalar o aplicativo remove todos os arquivos importados.


<!-- /coderabbit-ai-generated:v1 -->
## Compilação

Instale JDK 17, Android SDK Platform 35, Build Tools 34.0.0, NDK 24.0.8215888 e CMake 3.22.1. Defina `ANDROID_HOME` para o SDK e execute `./scripts/build-apk.sh`. O script baixa a revisão fixada do código do Winlator, aplica o patch e gera `build/south-park-launcher-debug.apk`. O APK de depuração usa uma chave de depuração e não é uma versão de produção.

O GitHub Actions também compila o APK e o disponibiliza como artefato da execução.

## Créditos

O ambiente de execução é derivado do Winlator, distribuído sob a [LGPL-2.1](https://github.com/brunodev85/winlator-app/blob/f8a211ce7fd776de9a2642b45d166016876eaa86/LICENSE). Consulte o projeto original para seus créditos e dependências.
