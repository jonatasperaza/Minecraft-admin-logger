<img src="docs/logo.png" width="128" alt="Ícone do AdminLogger">

# AdminLogger

Guarda o que os jogadores fazem no seu servidor, em arquivos simples que abrem em qualquer editor de texto. Os jogadores não precisam instalar nada.

[English](README.md)

**Download:** [CurseForge](https://www.curseforge.com/minecraft/mc-mods/adminlogger) · [Modrinth](https://modrinth.com/mod/adminlogger) · [GitHub Releases](https://github.com/jonatasperaza/Minecraft-admin-logger/releases)

## Para descobrir quem foi

Olhe para o bloco e use `/adminlogger lookup`. Ele mostra quem quebrou, colocou ou abriu aquele bloco, e o que entrou ou saiu do baú.

## O que ele registra

- Comandos, com senhas e tokens escondidos
- Chat, entradas, saídas e mortes
- Blocos quebrados e colocados
- Baús e outros containers: quem abriu, o que colocou e o que tirou
- Itens jogados no chão e coletados
- Mudanças de modo de jogo, teleportes e trocas de dimensão
- Opcional: o inventário do jogador ao morrer e ao sair

## O que ele não faz

- Não há rollback: ele mostra o que aconteceu, mas não desfaz.
- Alguns armazenamentos de mods não usam o sistema padrão de containers, e o conteúdo deles não é registrado.

## Instalação

| Minecraft | Loader | Java | Última versão |
|---|---|---|---|
| 26.1.2 | NeoForge 26.1.2.94 ou mais novo | 25 | 2.4.0 |
| 1.21.1 | NeoForge 21.1.233 ou mais novo | 21 | 2.4.0 |
| 1.20.1 | Forge | 17 | 2.3.1, sem o `lookup` |

Coloque o `.jar` na pasta `mods` do servidor e reinicie.

## Comandos

Para operadores.

| Comando | |
|---|---|
| `/adminlogger lookup` | Quem quebrou, colocou ou abriu o bloco para onde você olha: os últimos 10 registros dos últimos 7 dias |
| `/adminlogger lookup <x> <y> <z> [dias]` | O mesmo para qualquer posição, voltando até 365 dias |
| `/adminlogger status` | O que está ligado e o caminho completo dos logs |
| `/adminlogger stats` | Eventos da sessão, por categoria e jogador |
| `/adminlogger reload` | Lê a configuração de novo |

## Onde ficam os logs

`logs/adminlogger/<jogador>/` tem um arquivo por dia e categoria. `logs/adminlogger/_global/` junta todo mundo.

Se você hospeda no seu próprio PC, por exemplo com o Essential, procure dentro da pasta do modpack.

## Configuração

Fica em `config/adminlogger-common.toml`, com uma explicação em cada opção. As mais usadas estão na [tabela em inglês](README.md#configuration).

**Alertas:** `enableAlerts = true` avisa os operadores online quando um jogador, comando ou categoria observada aparece. Para o Discord, preencha `discordWebhookUrl` e ligue `discordWebhookEnabled`. Não mostre essa URL a ninguém: quem tem o endereço consegue postar no seu canal.

## Problemas

Abra uma [issue](https://github.com/jonatasperaza/Minecraft-admin-logger/issues) com a versão do Minecraft, o modpack ou a lista de mods e o `latest.log` do servidor. Tire do log o que for privado.

## Apoie

O AdminLogger é gratuito. Se ele ajuda o seu servidor, você pode apoiar o desenvolvimento:

[![Apoiar no GitHub](https://img.shields.io/badge/Sponsor-GitHub-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/jonatasperaza)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy_Me_a_Coffee-FFDD00?style=for-the-badge&logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/jonatasperaza)

## Licença

[MIT](LICENSE)
