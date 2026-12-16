# Plano do projeto: Islands of Create

Mod NeoForge para Minecraft 1.21.1 (Java 21) que gera o overworld em ilhas
flutuantes, no estilo do Aether, pensado para jogar com o Create Aeronautics.

Mod id: `islands_of_create`

## Partes

| # | Parte | Entrega |
|---|-------|---------|
| 0 | Repositório e base | `PLANO.md`, `.gitignore`, `LICENSE`, `README.md` inicial |
| 1 | Esqueleto do projeto | Gradle, `neoforge.mods.toml`, classe principal, registros vazios |
| 2 | Configuração (TOML) | `ModConfigSpec` com validação cruzada |
| 3 | Grade de ilhas | `IslandGrid` puro e determinístico, com testes JUnit |
| 4 | Biome source | Biomas de terra por temperatura/umidade; `minecraft:the_void` no vazio |
| 5 | Chunk generator | Máscara de altura por coluna, pedra/terra/grama, cones, cavernas, minérios |
| 6 | Tipos de mundo | Ativação em "Padrão", "Amplificado" e "Biomas Grandes" |
| 7 | Estruturas | Só sobre ilhas; vilas no centro das ilhas grandes |
| 8 | Compatibilidade e desempenho | Create Aeronautics / Sable, cache por região |
| 9 | Documentação e entrega | README completo, limitações conhecidas |

## Espaçamento entre ilhas

Grade de células de `C = 1600` blocos, com jitter de `J = 500` (±250) na
posição do centro de cada ilha. Exatamente uma ilha por célula.

- Mínimo: `C - J - (r1 + r2) = 1100 - 400 = 700 >= 650`
- Máximo: `C + J - (r1 + r2) = 2100 - 120 = 1980 <= 2000`
- Ilha inicial (centro fixo em 0,0, raio 125): mínimo `1350 - 125 - 200 = 1025`,
  máximo `1850 - 125 - 60 = 1665`
- Diagonais ficam mais afastadas que as ortogonais, então só as vizinhas
  ortogonais precisam respeitar o limite máximo.
- A distância é calculada no plano horizontal (conservador em relação às
  camadas de altura).

A configuração deriva `C` e `J` das distâncias mínima e máxima e recusa
combinações que violem essas garantias.

## Decisões de design

1. Estruturas por tag de bioma: `the_void` fora das tags impede estruturas no vazio.
2. Vilas com `StructurePlacement` próprio, no centro de ilhas grandes.
3. Uma ilha por célula, para garantir o limite máximo de distância.

## Riscos

- Compilar neste ambiente pode não ser possível (rede restrita).
- Suporte a "Amplificado" e "Biomas Grandes" é a parte tecnicamente mais incerta.
- Compatibilidade com Create Aeronautics e Sable só se confirma jogando.
