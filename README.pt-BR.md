<div align="center">

<img src="docs/icon.png" width="96" alt="Logomarca do EasyFileExplorer">

# EasyFileExplorer

**Um gerenciador de arquivos para Android, calmo e rápido: veja o que ocupa o celular, navegue pelo armazenamento interno e pelo cartão microSD e faça limpeza com revisão antes de qualquer remoção.**

![Android 11+](https://img.shields.io/badge/Android-11%2B-111111?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5-111111?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-111111)
![Sem internet](https://img.shields.io/badge/rede-nenhuma-E5322D)
![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-111111)

[English](README.md)

</div>

## Telas

| Painel | Arquivos | Limpar | Tema escuro |
|---|---|---|---|
| ![Painel](docs/screenshots/cockpit.png) | ![Arquivos](docs/screenshots/files.png) | ![Limpar](docs/screenshots/clean.png) | ![Escuro](docs/screenshots/dark.png) |
| Mostrador por armazenamento, memória, apps e espaço por categoria | Armazenamentos, acesso rápido, favoritos, caminho clicável, lista ou grade | Grupos de candidatos, cada um revisado antes de remover | Segue o sistema, ou escolha claro ou escuro |

## Por que existe

Os gerenciadores de arquivos do Android costumam ser crus (duas barras de progresso e uma lista) ou
cheios de recursos que pouca gente usa: transferência para o PC, compartilhamento em rede, root,
encerrador de processos. Eu queria uma tela que dissesse quanto cada armazenamento está ocupado e quanto
dá para liberar, e chegar dali a qualquer pasta ou foto em um ou dois toques.

## Recursos

- **Painel:** mostrador com régua por armazenamento (interno, microSD, pen drive), memória,
  quantidade de apps, espaço por categoria, última análise de pastas e quanto pode ser liberado.
- **Navegação:** dois blocos grandes, Interno e Externo (microSD ou pen drive), depois lista e grade, caminho clicável, acesso rápido (Download, Câmera, Imagens, Documentos,
  Músicas, Vídeos), favoritos, ordenação por nome, tamanho, data ou tipo, arquivos ocultos, seleção
  múltipla e busca por nome (sem diferenciar maiúsculas nem acentos).
- **Operações:** copiar, mover, renomear, nova pasta, compartilhar, compactar em ZIP, extrair ZIP e
  propriedades. Operações longas rodam em serviço de primeiro plano, com progresso, cancelar e a escolha
  Substituir / Manter os dois / Pular em conflitos. Cópia cancelada nunca deixa arquivo pela metade.
- **Fotos:** grade de miniaturas (inclusive quadro de vídeo) e visualizador em tela cheia com zoom por
  pinça e toque duplo, passando pelas fotos da pasta na ordem escolhida.
- **Modo Live:** todas as fotos e vídeos em bolhas numa colmeia que diminuem nas bordas da tela, com
  rolagem infinita; toque para abrir. Filtro Interno ou Externo.
- **Buscar:** onde os downloads costumam parar (navegadores, WhatsApp, Telegram, Bluetooth, capturas de
  tela e outros) com a quantidade de arquivos, os arquivos adicionados mais recentemente e uma busca que
  acha qualquer arquivo do disco pelo nome enquanto você digita.
- **Uso do disco:** uma análise em segundo plano ordena as pastas por tamanho, com detalhamento e os 50
  maiores arquivos. O resultado fica salvo; análise com mais de 24 horas é refeita sozinha.
- **Limpeza:** arquivos grandes (100 MB ou mais), duplicados (a cópia mais antiga fica), APKs de apps já
  instalados, downloads com mais de 90 dias, pastas vazias, cache de miniaturas e temporários.
- **Lixeira:** excluir move para a pasta `.EasyTrash` do mesmo armazenamento (instantâneo, até para
  arquivos enormes), com restaurar, desfazer e limpeza automática após 7, 30 ou 90 dias.
- **Idiomas:** English, Português (Brasil), Español, Français e 简体中文, com o idioma por app do Android.

## Como funciona

```
Interface Compose ── ViewModels ── camada de dados (Kotlin puro, com testes)
                                    ├─ FileLister / FileOps / ZipOps   java.io em qualquer volume
                                    ├─ TrashStore                       .EasyTrash/<id> + index.json
                                    ├─ VolumeScanner + ScanCache        varredura iterativa, cache JSON
                                    ├─ Cleaner + DuplicateFinder        tamanho → SHA-256 de 64 KB → completo
                                    └─ CategoryUsage / DeviceStats      MediaStore, ActivityManager, bateria
```

Os armazenamentos vêm do `StorageManager`: um microSD num leitor USB-C ou um pen drive aparece assim que
é montado. Dá para renomear cada um; o nome fica guardado pelo UUID do volume.

## Instalação

1. Baixe `EasyFileExplorer-vX.Y.Z.apk` em [Releases](https://github.com/dellanio/easy-file-explorer/releases).
2. Abra no celular e permita instalar dessa origem quando o Android perguntar.
3. Na primeira abertura, conceda **Acesso a todos os arquivos**. O app precisa disso para ler e organizar
   todas as pastas do armazenamento interno e do cartão.

O APK é assinado com a minha chave pessoal. O SHA-256 do certificado é
`d42ed3e536163af285077eaf12fccfbb0acf72732c41c5b37a533917375ee134`; confira com
`apksigner verify --print-certs`.

## Limitações honestas

- **Não está na Google Play.** A Play restringe "Acesso a todos os arquivos" a poucos tipos de app; este
  é distribuído como APK.
- **`Android/data` e `Android/obb` são fechadas.** Desde o Android 11 nenhum gerenciador abre essas
  pastas; o app mostra que estão protegidas e a análise informa quantas não conseguiu ler.
- **Cache de outros apps não pode ser limpo por um app.** O cartão "Cache dos apps" abre as configurações
  de armazenamento do Android.
- **Os números são medidos, não estimados.** O total de cada armazenamento vem da mesma API de
  Configurações › Armazenamento. O espaço por categoria vem do MediaStore, então arquivos que o Android
  não indexou entram em "Apps e sistema". Tamanhos usam unidades decimais (1 GB = 1.000.000.000 bytes).
- **Duplicado exige conteúdo idêntico.** Uma foto editada é outro arquivo.

## Segurança e privacidade

O app **não tem permissão de internet**: nada sai do celular, e a CI rejeita qualquer build que peça essa
permissão. Sem analytics, anúncios ou contas. Arquivos compartilhados passam por um `FileProvider` não
exportado com permissão de leitura de uso único, e a extração de ZIP recusa entradas que escapariam da
pasta de destino. Detalhes em [docs/PRIVACY.md](docs/PRIVACY.md).

## iOS

Há uma versão SwiftUI em [`ios/`](ios/). Ela reproduz o painel, a navegação de pastas, os visualizadores, a busca, a limpeza e a lixeira dentro do sandbox do iOS. Detalhes e limites: [ios/README.md](ios/README.md).

```bash
cd ios
xcodebuild -project LlanioFiles.xcodeproj -scheme LlanioFiles \
  -destination 'platform=iOS Simulator,name=iPhone 18 Pro' build
```

Abra `ios/LlanioFiles.xcodeproj` no Xcode para rodar no simulador ou no aparelho.

## Build e testes

Requisitos: JDK 21 e Android SDK (plataforma 37.1, build-tools 37.0.0).

```bash
./gradlew :app:testDebugUnitTest     # testes (operações, lixeira, análise, limpeza, busca)
./gradlew :app:lintRelease           # lint, falha em erro
./gradlew :app:assembleDebug         # APK de debug
```

O release é assinado a partir do `local.properties` (`efe.storeFile`, `efe.storePassword`, `efe.keyAlias`,
`efe.keyPassword`) ou das variáveis `EFE_*`; nada da chave fica no repositório. A CI roda testes e lint em
todo pull request e publica um release assinado para cada tag `v*`.

## Histórico

Veja [docs/CHANGELOG.md](docs/CHANGELOG.md).

## Licença

[MIT](LICENSE). Recursos de terceiros (fonte Inter, SIL OFL 1.1) estão em [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
