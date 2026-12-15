# Aldeano Ñaja Ñaja (Forge 1.20.1)

Mod troll de aldeanos. No agrega items ni bloques: cambia el comportamiento de los aldeanos.

## Como funciona
1. **Nacimiento:** cada aldeano, la primera vez que aparece, tiene un 8% de **nacer** ñaja ñaja. No se contagia ni se
   adquiere despues. Puede tener cualquier oficio. No se ve diferente a los demas.
2. **Identificarlo:** clic derecho con un **catalejo** sobre un aldeano. Dice si es ñaja ñaja, si tiene los tratos
   contaminados o si parece normal.
3. **Contaminacion:** si un aldeano sano convive mas de **3 dias de Minecraft** a menos de 32 bloques de un ñaja ñaja,
   sus tratos "utiles" (los que te dan objetos, no los que le dan esmeraldas) se cambian por un objeto al azar.
   Dado justo: todos los objetos registrados (vanilla + mods, con huevos de generacion) tienen la misma probabilidad.
   Los tratos nuevos que gane al subir de nivel tambien salen al azar.
4. **Muerte del ñaja ñaja:** durante **3 dias** los aldeanos te cobran el doble (a ti si lo mataste tu; a todos los
   jugadores si murio por otra causa). El alza se conserva aunque mueras.
5. **Modo estandar:** cuando un aldeano contaminado pasa **3 dias sin ningun ñaja ñaja cerca**, recupera sus tratos originales.
   Asi, tras matar al ñaja ñaja, a los 3 dias termina el alza y los tratos vuelven a la normalidad.

## Comandos de prueba (operador)
- `/najanaja spawn` genera un aldeano ñaja ñaja donde estas
- `/najanaja contaminar` contamina de inmediato a los aldeanos a 32 bloques
- `/najanaja restaurar` los devuelve a la normalidad
- `/najanaja alza` / `/najanaja alza_off` activa o quita tu alza de precios

## Ajustes
Arriba de `src/main/java/com/najanaja/NajaLogic.java`: probabilidad de nacer ñaja ñaja, radio, dias, factor del alza
y lista de objetos prohibidos en los tratos al azar.

## Compilar
Igual que los otros mods: repositorio nuevo en GitHub + workflow, o JDK 17 + `gradlew build`.
Todos los jugadores necesitan el mismo .jar (para los textos).
