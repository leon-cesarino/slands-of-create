# Plano do projeto: Islands of Create

Mod NeoForge para Minecraft 1.21.1 (Java 21) que gera o overworld em ilhas
flutuantes, no estilo do Aether, pensado para jogar com o Create Aeronautics.

Mod id: `islands_of_create`

## Partes

| # | Parte | Entrega |
|---|-------|---------|
| 0 | Repositório e base | `PLANO.md`, `.gitignore`, `LICENSE`, `README.md` inicial |
| 1 | Esqueleto do projeto | Gradle, `neoforge.mods.toml`, classe principal, registros vazios |
| 2 | Configuração (TOML) | `ModConfigSpec` + `IslandSettings` com validação cruzada e testes |
| 3 | Grade de ilhas | `Island` e `IslandGrid` puros e determinísticos, com testes JUnit |
| 4 | Biome source | `IslandBiomeSource`: biomas de terra por temperatura/umidade; `minecraft:the_void` no vazio |
| 5 | Chunk generator | Subclasse de `NoiseBasedChunkGenerator`; relevo via `IslandShape`; superfície, minérios. Etapas: 1 relevo (feita), 2 esqueleto/pedra (feita), 3 superfície (feita), 4 vazio e alturas (feita), 5 spawn (feita) |
| 6 | Tipos de mundo | Ativação em "Padrão", "Amplificado" e "Biomas Grandes" |
| 7 | Estruturas | Só sobre ilhas; vilas no centro das ilhas grandes. Etapas: 1 regras puras `StructureRules` com testes (feita), 2 gancho no gerador para bloquear estruturas fora das ilhas (pendente, precisa de teste no jogo), 3 vilas centradas e mais frequentes (pendente) |
| 8 | Compatibilidade e desempenho | Create Aeronautics / Sable, cache por região |
| 9 | Documentação e entrega | README completo, limitações conhecidas |

## Espaçamento entre ilhas (versão atual)

Distribuição por amostragem com prioridade (tipo Poisson), por célula de lado
`S = max(256, maxGap / 2)`:

- Cada célula tem um candidato com posição, raio e prioridade vindos da seed.
- Um candidato é aceito só se nenhum candidato em conflito tiver prioridade maior.
  Dois candidatos estão em conflito se a distância de borda a borda seria menor que
  `minGap + 20 + raio1 + raio2`.
- Garantia: duas ilhas aceitas nunca estão em conflito, então a distância mínima entre
  bordas é `minGap + 20` ou mais. Padrão atual: `minGap` = 350, raios 100 a 300.
  Medido (seeds 1, 42, 12345): menor borda-a-borda de 380 blocos, vizinho médio
  em torno de 1030 blocos entre centros, raio médio de 195.
  A distância mínima foi reduzida de 650 para 350 e os raios aumentados
  (60–200 para 100–300) por escolha do usuário, após teste em jogo: ilhas pequenas
  e muito espaçadas.
- Sem garantia de distância máxima. Medido (seeds 1, 42, 12345): vizinho mais
  próximo em média 1150 a 1200 blocos, máximo de 1800 a 2400. `maxGap` define a
  densidade média.
- A ilha inicial fica em (0, 0) com prioridade máxima.

Histórico: a versão com grade e uma ilha por célula garantia o máximo de 2000,
mas a distribuição ficava visivelmente em grade, mesmo girada. Essa versão foi
trocada a pedido, aceitando o máximo não garantido.

## Decisões de design

1. Estruturas por tag de bioma: `the_void` fora das tags impede estruturas no vazio.
2. Vilas com `StructurePlacement` próprio, no centro de ilhas grandes.
3. Uma ilha por célula, para garantir o limite máximo de distância.
4. A altura da camada (-50, 20, 150) é o meio vertical da ilha. Assim a camada
   baixa, com espessura de até 45, passa do fundo do mundo e é cortada, como pedido.
5. A ilha inicial não recebe vila (o spawn fica no centro dela). Vilas só em
   ilhas com raio de pelo menos 100 blocos.
6. Hash SplitMix64 de (seed + seed offset, célula, sal): sem estado mutável, mesma
   ilha em qualquer ordem de chamada e thread. Um teste com valores fixos avisa se
   o algoritmo mudar.

7. **Seed da grade (Parte 4).** O `BiomeSource` recebe só um `Climate.Sampler`, nunca
   a seed. A grade usa uma impressão digital (hash de valores de clima em 8 pontos
   fixos), igual para biome source, gerador e estruturas, e determinística a partir
   da seed. `IslandGrids.forSampler` entrega a mesma grade a todos.
8. **O chunk generator precisa estender `NoiseBasedChunkGenerator`.** Pelo que sei do
   `ChunkMap`, o servidor só monta ruídos de clima reais para esse tipo; para
   qualquer outro gerador usa um sampler zerado, e a impressão digital deixaria de
   depender da seed. Por isso a Parte 5 sobrescreve a geração de terreno, mas herda
   da classe de ruído. (A confirmar no primeiro teste em jogo.)
9. Biomas de terra são "slots" (`LandBiome`) mapeados a biomas reais pelo JSON do
   tipo de mundo, então um datapack pode trocá-los, inclusive por biomas de outros mods.
10. Os presets "Padrão", "Amplificado" e "Biomas Grandes" são sobrescritos na Parte 6
    (`worldgen/world_preset/normal|amplified|large_biomes.json`), cada um com as
    configurações de ruído do próprio tipo. "Biomas Grandes" aumenta de fato a escala
    dos biomas; "Amplificado" não tem como alterar o relevo, porque o relevo é nosso.

11. Minérios vêm das features vanilla do bioma (que só substituem pedra), então
    ficam dentro das ilhas sem código novo. Mas as features do bioma também podem
    gerar lagos e água: isso é resolvido na etapa 4 (vazio e alturas).

12. Estado após a Parte 5: o gerador existe e tem relevo, superfície, cavernas,
    vazio sem água/lava/bedrock e alturas de heightmap. Ainda NÃO aparece no menu
    de criação de mundo: falta o preset (Parte 6). O X/Z do spawn vem da busca de
    bioma do Minecraft, que pode não cair na ilha inicial; verificar no jogo e, se
    preciso, tratar `LevelEvent.CreateSpawnPosition`.

13. Presets (Parte 6): `data/minecraft/worldgen/world_preset/normal.json`,
    `amplified.json` e `large_biomes.json`. Padrão usa as configurações do
    overworld; Biomas Grandes usa `biome_scale: 4.0`, que amostra o clima em escala
    4 vezes menor; Amplificado usa as configurações amplified, mas o relevo é
    nosso, então ele não muda a altura das ilhas (limitação conhecida). Nether e
    End vêm do vanilla. Sobrescrever os presets vanilla depende de o NeoForge
    carregar os JSON do mod por cima dos do vanilla: confirmar no jogo.

14. Formas orgânicas (revisão após teste em jogo): `IslandOutline` varia o raio do
    contorno com a direção (entre 60% e 100% do raio nominal). O espaçamento usa
    60% como raio real mínimo no limite máximo, então a garantia de distância
    mínima continua valendo para o contorno real. A garantia de 2000 como máximo
    foi abandonada (ver item 15).
15. A grade girada foi substituída pela amostragem por prioridade (ver acima).
    A grade deixava a distribuição visivelmente regular, mesmo com a rotação.

## Riscos

- Compilar neste ambiente pode não ser possível (rede restrita).
- Suporte a "Amplificado" e "Biomas Grandes" é a parte tecnicamente mais incerta.
- Compatibilidade com Create Aeronautics e Sable só se confirma jogando.
