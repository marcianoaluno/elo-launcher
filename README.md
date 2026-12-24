# Elo Launcher

Tela inicial (launcher) para Android, simples e acessível, feita para
funcionar bem com leitor de tela, com botões e letras grandes e tudo em
português do Brasil.

Criado por **Marciano dos Santos**, professor, natural de Maceió,
Alagoas, pessoa com deficiência visual e especialista em acessibilidade.
O Elo Launcher faz parte dos projetos acessíveis dele, junto do Elo Voz
(leitor de tela) e do canal Elo Acessível.

## O que ele faz

- Relógio e data em português na tela inicial
- Botões grandes: Todos os aplicativos, Telefone, Configurações do
  celular e Configurações do Elo Launcher
- Todos os aplicativos em ordem alfabética, de A a Z, direto, sem
  anúncio de lista repetindo ao deslizar com o leitor de tela
- Busca de aplicativos em português, sem precisar de acento
- Favoritos na tela inicial: toque e segure para fixar ou remover
- Menu ao tocar e segurar num aplicativo: Abrir, fixar/remover dos
  favoritos, Informações do aplicativo (limpar dados e permissões),
  Desinstalar e Cancelar, com confirmação falada
- Configurações próprias em português, com "Definir como tela inicial
  padrão" no topo, tema claro/escuro e papel de parede
- Sobre: "Por Marciano dos Santos"

## Acessibilidade

Acessibilidade é o critério do projeto: tudo em português para o
leitor de tela, sem textos de dica atrapalhando, deslize item por item
direto de um aplicativo para o outro e opções fáceis de achar nas
configurações.

## Código-fonte

- `AndroidManifest.xml` — manifesto (pacote `br.com.marciano.elolauncher`,
  versão 2.4-elo, minSdk 26, targetSdk 35)
- `src/marciano/launcher/` — código Java (tela inicial, gaveta de
  aplicativos, configurações e definição como tela inicial padrão)
- `res/` — ícone do aplicativo

Sem APK, sem chave de assinatura e sem dados pessoais neste repositório.
