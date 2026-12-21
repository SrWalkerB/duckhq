<p align="center">
  <img src="docs/logo.png" width="160" alt="Logo do DuckHQ: um pato mascarado lendo uma HQ">
</p>

<h1 align="center">DuckHQ</h1>

<p align="center">
  Leitor e organizador de HQs, mangás e webtoons para Android.<br>
  <b>Grátis, open source, sem anúncios e sem rastreamento.</b>
</p>

---

## Baixar

Site do projeto: **https://srwalkerb.github.io/duckhq/**


Baixe o APK mais recente em **[Releases](https://github.com/SrWalkerB/duckhq/releases/latest)**, abra no celular e permita a instalação desta fonte quando o Android pedir. Funciona no Android 8.0 ou mais novo.

## Por que existe

Cansei de abrir uma HQ no celular e receber "formato não encontrado". O DuckHQ abre os formatos de quadrinhos mais comuns, organiza tudo sozinho em séries e lembra onde você parou.

**É um app livre de verdade:**

- 💸 **Grátis**, para sempre.
- 🚫 **Sem anúncios**, sem compras dentro do app, sem assinatura.
- 🔒 **Sem rastreamento**: não pede internet e não coleta nada. Seus arquivos não saem do celular.
- 📖 **Código totalmente aberto** sob a licença MIT: leia, modifique, distribua e contribua.

## Recursos

- **Formatos:** CBZ/ZIP, CBR/RAR (RAR4), PDF e pastas de imagens. O formato real é detectado pelo conteúdo do arquivo, não pela extensão.
- **Biblioteca automática:** o app procura HQs no **celular todo** (Download, Documents, anexos do WhatsApp e do Telegram, cartão SD…) ou só nas pastas que você escolher. Ele gera as capas e agrupa tudo por série.
- **Ocultar** o que não é HQ: segure uma série ou edição e toque em Ocultar. Elas voltam em Ajustes › HQs ocultas.
- **Metadados:** lê o `ComicInfo.xml` quando existe. Quando não existe, entende o nome do arquivo (`[Grupo]Serie_01[2015].cbz`, `Serie #12 (2021).cbr`, `One Piece Cap 1050.cbz`…). Dá para editar tudo à mão.
- **Leitor:** zoom com pinça e toque duplo, toque nas bordas para virar, modo **mangá** (direita para a esquerda) e **webtoon** (rolagem vertical), ajuste por largura, altura ou tela inteira, controle de brilho e tira de miniaturas.
- **Progresso salvo** automaticamente: "Continuar lendo", lidas e não lidas, favoritas.
- **Busca e filtros** por série, ano, grupo, formato e status.
- Tema claro e escuro.

## Capturas

<p>
  <img src="docs/screenshots/biblioteca.png" width="240" alt="Biblioteca com Continuar lendo e séries">
  <img src="docs/screenshots/leitor.png" width="240" alt="Leitor com miniaturas das páginas">
  <img src="docs/screenshots/leitura-ajustes.png" width="240" alt="Ajustes de leitura: direção, ajuste da página e brilho">
</p>
<p>
  <img src="docs/screenshots/serie.png" width="240" alt="Série com edições lidas e não lidas">
  <img src="docs/screenshots/detalhes.png" width="240" alt="Detalhes da HQ com metadados do ComicInfo.xml">
  <img src="docs/screenshots/tema-escuro.png" width="240" alt="Biblioteca no tema escuro">
</p>
<p>
  <img src="docs/screenshots/boas-vindas.png" width="240" alt="Tela de boas-vindas">
  <img src="docs/screenshots/ajustes.png" width="240" alt="Ajustes do app">
</p>

<sub>As HQs das capturas ("O Pato Mascarado", "Patrulha Lagoa"…) são de demonstração, feitas com o próprio mascote do app.</sub>

## Sobre a permissão de arquivos

Para procurar no celular todo, o Android pede o "Acesso a todos os arquivos". O DuckHQ só **lê** os arquivos para montar a biblioteca: não apaga, não altera e não envia nada para lugar nenhum (o app nem tem permissão de internet). Se preferir não dar essa permissão, use "Escolher uma pasta", que funciona sem ela.

## Como compilar

Requisitos: JDK 17 ou mais novo e o Android SDK (API 36).

```bash
git clone https://github.com/SrWalkerB/duckhq.git
cd duckhq
./gradlew assembleDebug        # gera app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # testes do leitor de nomes de arquivo
```

Para instalar num aparelho conectado: `./gradlew installDebug`.

Para gerar um APK de release assinado, crie um `keystore.properties` na raiz (fora do git) com `storeFile`, `storePassword`, `keyAlias` e `keyPassword` e rode `./gradlew assembleRelease`. Sem esse arquivo, a release é assinada com a chave de debug.

## Tecnologias

Kotlin, Jetpack Compose, Room, DataStore, Storage Access Framework, Coil e [junrar](https://github.com/junrar/junrar). Android 8.0 (API 26) ou mais novo.

## Contribuindo

Issues e pull requests são bem-vindos. Ideias no radar: suporte a RAR5/7z, EPUB, páginas duplas no modo paisagem e exportação de progresso.

## Licença

[MIT](LICENSE). Use como quiser.
