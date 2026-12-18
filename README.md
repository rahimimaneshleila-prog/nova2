# Nova Ranks (Forge 1.20.1)

Build:  JDK 17 + Gradle 8.1.1  ->  `gradle build`  ->  build/libs/novaranks-1.0.0.jar
(or open the folder in IntelliJ / Eclipse as a Gradle project and run the `build` task)
The jar must be installed on the SERVER and on every CLIENT (GUI needs it).

## Commands
/nova                          open admin panel (OP level 2+)
/rank                          player panel (everyone)
/nova give <player> <rankId> [duration]
      duration: 30 | 30d | 1mo | 3mo | 12h | 2w | perm      (default: perm)
      giving the SAME rank again extends the time (renewal)
/nova remove <player>          back to default rank
/nova info <player>
/nova list
/nova reload

## Website bot (RCON)
1 month : nova give {player} {rank_id} 1mo
3 months: nova give {player} {rank_id} 3mo
Expiry is automatic (checked every second, also for offline players).

## Data
<world>/novaranks/ranks.json , players.json
Built-in ranks: default, admin (admin = all access, cannot be deleted)
