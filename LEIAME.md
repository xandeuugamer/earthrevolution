# Earth Revolution 0.1.0 (NeoForge 1.21.1)

## Compilar (precisa do JDK 21 e de internet)
- Windows: `gradlew.bat build`
- Linux/macOS: `./gradlew build`

O mod sai em `build/libs/earthrevolution-0.1.0.jar`; copie para a pasta `mods`.
Para testar sem instalar: `gradlew runClient`.

## Comandos
- /earthrevolution nation create | list | join <nação> | edit <nação>
- /earthrevolution nation banner <nação>   (operador)
- /earthrevolution town create|edit|delete <nação> <cidade>

Nomes com espaço ou acento vão entre aspas: "São Paulo".

## Roteiro de teste
1. Craftar e colocar o Townhall: "Entrar em uma nação" deve estar desabilitado.
2. Criar nação com bandeira e, em seguida, a cidade.
3. Conferir o minimapa, apertar M, arrastar, dar zoom, ligar/desligar as cores.
4. Tentar colocar outro Townhall dentro da área.
5. Sair e entrar no mundo: os dados devem continuar lá.
6. Em servidor com dois jogadores: o mapa do outro deve atualizar.
