# ✦ Constelarium

Mod de magia astral para **Minecraft 1.20.1** (**Forge 47.3+**, Java 17). As constelações emprestam seu poder a quem aprende a ler o céu.

## Instalação
1. Instale o Forge 1.20.1 (47.3.0 ou superior).
2. Coloque o `.jar` na pasta `mods` (cliente e servidor).

## Como jogar
1. Minere **astralita** (Y -48 a 48, picareta de ferro).
2. Faça o **Grimório** (livro + fragmento, sem forma) e o **Cajado de Aprendiz** (fragmento + 2 gravetos em diagonal).
3. Coloque o **Altar Astral** a céu aberto. À **noite**, clique nele segurando um catalisador.
4. Conjure com o botão direito. Troque de magia com **G**, com agachar + botão direito ou no grimório.

## Éter e Sintonia
- Éter máximo de 100, +25 por nível de Sintonia (até 200).
- Regenera 2/s, em dobro à noite a céu aberto, e +1/s com o **Amuleto de Éter** na mão secundária.
- O **Elixir de Éter** restaura 60.
- A Sintonia sobe conjurando (acertar inimigos rende mais): níveis em 60 / 180 / 400 / 800 pontos.

## Constelações
| Magia | Tipo | Éter | Recarga | Sintonia | Catalisador | Níveis de XP |
|---|---|---|---|---|---|---|
| Lança Estelar | ataque | 10 | 0,8 s | 1 | (inicial) | 0 |
| Passo do Cometa | mobilidade | 15 | 4 s | 1 | Pena | 2 |
| Lente Lunar | utilidade | 15 | 12 s | 1 | Cenoura dourada | 2 |
| Égide de Órion | defesa | 30 | 20 s | 2 | Escudo | 4 |
| Aurora | cura em área | 35 | 18 s | 2 | Fatia de melancia reluzente | 5 |
| Poço Gravitacional | controle | 40 | 14 s | 3 | Pérola do Ender | 7 |
| Chuva de Meteoros | ataque em área | 55 | 20 s | 4 | Carga de fogo | 10 |
| Supernova | suprema | 100 | 60 s | 5 | Coração Estelar | 15 |

O **Cajado Astral** (Coração Estelar no topo, cajado no centro, fragmentos aos lados, bloco de ouro embaixo) dá +30% de poder e -20% de recarga.

## Arauto do Vazio (chefe)
Com Sintonia 3, use o **Sigilo do Vazio** no altar à noite. Ele dispara salvas, se teleporta, puxa jogadores e enfurece abaixo de 50% de vida. Deixa Corações Estelares.

## Compilar
Requer JDK 17, Gradle 8.8, Python 3 com `numpy` e `pillow`, e `ffmpeg`.
```bash
pip install numpy pillow
python3 tools/generate_assets.py   # texturas, sons e JSONs
gradle wrapper --gradle-version 8.8
./gradlew build                    # jar em build/libs/
```
`./gradlew runClient` abre o jogo de desenvolvimento.

O GitHub Actions (`.github/workflows/build.yml`) executa esses passos a cada push e anexa o `.jar` à execução.

## Comandos (operador)
`/constelarium learnall` · `/constelarium attune <1-5>` · `/constelarium refill`

## Trocar assets
Texturas, sons e JSONs saem de `tools/generate_assets.py`. Para usar arte própria, substitua o arquivo e remova sua geração do script.
