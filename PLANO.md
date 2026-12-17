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
| 7 | Estruturas | Só sobre ilhas; vilas no centro das ilhas grandes |
| 8 | Compatibilidade e desempenho | Create Aeronautics / Sable, cache por região |
| 9 | Documentação e entrega | README completo, limitações conhecidas |

## Espaçamento entre ilhas

Grade de células de lado `C`. O centro de cada ilha é deslocado de `[-h, h]` em
x e em z em relação ao centro da célula. Exatamente uma ilha por célula. Para
duas células vizinhas na ortogonal, a diferença dos deslocamentos fica em
`[-J, J]`, com `J = 2h`:

- `dx` entre centros fica em `[C - J, C + J]` e `dz` em `[-J, J]`
- distância mínima entre centros: `C - J`
- distância máxima entre centros: `sqrt((C + J)^2 + J^2)` (o deslocamento
  perpendicular conta, por isso não basta `C + J`)

Com raios em `[rMin, rMax]` e margem de segurança `m = 20`, definimos
`a = minGap + 2*rMax + m` e `b = maxGap + 2*rMin - m`. Escolhe-se `C = a + J`
e o maior `J` par com `(a + 2J)^2 + J^2 <= b^2`. Existe solução se `b >= a`.

Com os valores padrão (650 a 2000, raios 60 a 200): `a = 1070`, `b = 2100`,
`C = 1556`, `h = 243` (`J = 486`).

- Mínimo borda a borda: `1556 - 486 - 400 = 670 >= 650`
- Máximo borda a borda: `sqrt(2042^2 + 486^2) - 120 = 1979 <= 2000`
- Ilha inicial (centro fixo em 0,0, raio 125, sem jitter): mínimo
  `(1556 - 243) - 125 - 200 = 988`, máximo
  `sqrt(1799^2 + 243^2) - 125 - 60 = 1630`
- Diagonais ficam mais afastadas que as ortogonais, então só as vizinhas
  ortogonais precisam respeitar o limite máximo.
- A distância é calculada no plano horizontal (conservador em relação às
  camadas de altura).
- A forma de cada ilha nunca pode passar do raio nominal na horizontal; a
  margem `m` cobre apenas imprecisões de arredondamento.

A configuração deriva `C` e `h` das distâncias mínima e máxima e recusa
combinações que violem essas garantias (`IslandSettings`, com testes).

> Correção: a primeira versão deste plano usava `C = 1600` e `J = 500` com
> `C + J` como distância máxima, ignorando o deslocamento perpendicular. No
> pior caso isso dava cerca de 2038 blocos entre bordas, acima do limite.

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
    60% como raio real mínimo no limite máximo, então as garantias de 650 e 2000
    continuam valendo para o contorno real.
15. Grade girada: o reticulado é girado por um ângulo derivado da seed. Girar é
    isometria, então as distâncias não mudam, mas o alinhamento aos eixos some.
    Limitação: com um ilha por célula e as distâncias pedidas, a densidade ainda é
    quase regular. Mais aleatoriedade exigiria outro método (por exemplo,
    amostragem tipo Poisson), que é mais lento de consultar.

## Riscos

- Compilar neste ambiente pode não ser possível (rede restrita).
- Suporte a "Amplificado" e "Biomas Grandes" é a parte tecnicamente mais incerta.
- Compatibilidade com Create Aeronautics e Sable só se confirma jogando.
