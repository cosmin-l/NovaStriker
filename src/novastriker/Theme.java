package novastriker;

import java.util.function.Supplier;

import novastriker.Backgrounds.City;
import novastriker.Backgrounds.Corridor;
import novastriker.Backgrounds.Sky;
import novastriker.Backgrounds.Terrain;
import novastriker.Backgrounds.Weather;
import novastriker.BossArt.Shape;

import static novastriker.Backgrounds.Terrain.Decor.*;

/**
 * Definition of a generated sector (3..30): look, weather, enemy mix, music and boss.
 * Enemy pattern codes: S sine pair, A side arcs, D divers, V vee, G gunships, T turrets, K tanks,
 * W weavers, M mines, R rocks, B bomber, P spinners, X scout rain.
 */
final class Theme {
    final String name, bossName, patterns;
    final double scroll;
    final int scheme;
    final boolean ground;
    final Supplier<Background> bg;
    Weather weather = Weather.NONE;
    int weatherColor = 0xFCFCFC;
    Shape shape = Shape.WEDGE;
    int bossColor = 0x7C7C7C, bossAccent = 0xF83800, coreColor = 0xF83800;
    int tempo = 140, prog, key;

    private Theme(String name, String bossName, int scheme, String patterns, double scroll, boolean ground, Supplier<Background> bg) {
        this.name = name;
        this.bossName = bossName;
        this.scheme = scheme;
        this.patterns = patterns;
        this.scroll = scroll;
        this.ground = ground;
        this.bg = bg;
    }

    Theme weather(Weather w, int c) { weather = w; weatherColor = c; return this; }
    Theme boss(Shape s, int color, int accent, int core) { shape = s; bossColor = color; bossAccent = accent; coreColor = core; return this; }
    Theme music(int tempo, int prog, int key) { this.tempo = tempo; this.prog = prog; this.key = key; return this; }

    private static Terrain.Deco deco(Terrain.Decor k, int a, int b, int c, int d) { return new Terrain.Deco(k, a, b, c, d); }

    /** Themes for sectors 3..30 (index = sector - 3). */
    static final Theme[] ALL = {
        // 3
        new Theme("SCORCHED DUNES", "DUNE COLOSSUS", 2, "SSAADVGTKX", 0.5, true, () -> new Terrain(3,
                new int[]{0xE4B060, 0xFCD8A0, 0xB08040}, new int[]{0x2080C8, 0x105890, 0x60C0F0, 0xFCFCFC},
                new int[]{0x60A030, 0x88C048, 0x407020}, Terrain.Mode.RIVER, 0.6, 12,
                deco(CACTUS, 0x183810, 0x307820, 0x58A838, 0x8C5C30), deco(BOULDER, 0x503018, 0x8C5C30, 0xC08850, 0)))
                .weather(Weather.DUST, 0xFCD8A0).boss(Shape.CRAB, 0xC09050, 0xA81000, 0xF8B800).music(136, 0, 2),
        // 4
        new Theme("FROSTBITE TUNDRA", "GLACIER TITAN", 1, "SADVGTKW", 0.5, true, () -> new Terrain(4,
                new int[]{0xE0ECF8, 0xFCFCFC, 0xB8C8D8}, new int[]{0x88C8F0, 0x5898C8, 0xD0F0FC, 0xFCFCFC},
                new int[]{0xB0C8E0, 0xD0E0F0, 0x8098B8}, Terrain.Mode.RIVER, 1.0, 14,
                deco(PINE, 0x104830, 0x206848, 0x3C8C60, 0xFCFCFC), deco(BOULDER, 0x405870, 0x7890A8, 0xB8D0E8, 0)))
                .weather(Weather.SNOW, 0xD0E0F0).boss(Shape.FORTRESS, 0x88B8E0, 0x0078F8, 0x3CBCFC).music(128, 1, 7),
        // 5
        new Theme("MAGMA FLATS", "MAGMA LORD", 6, "SADGTKPV", 0.55, true, () -> new Terrain(5,
                new int[]{0x383030, 0x585050, 0x201818}, new int[]{0xF85800, 0xC02800, 0xF8B800, 0xFCF0A0},
                new int[]{0x702010, 0xA03018, 0x401008}, Terrain.Mode.RIVER, 1.4, 12,
                deco(BOULDER, 0x100808, 0x484040, 0x686060, 0xF85800), deco(CRYSTAL, 0x200818, 0x501838, 0x902060, 0xF878F8)))
                .weather(Weather.EMBERS, 0xF85800).boss(Shape.ORGANIC, 0x903018, 0xF8B800, 0xF85800).music(150, 2, 0),
        // 6
        new Theme("NEON METROPOLIS", "NEON OVERSEER", 4, "SAVGTKWXP", 0.6, true, () -> new City(6, City.Style.NEON,
                new int[]{0x282838, 0x404058, 0x181820, 0xF8B800, 0xF878F8, 0x3CBCFC}))
                .weather(Weather.RAIN, 0x5878A8).boss(Shape.SAUCER, 0x5838A8, 0xF878F8, 0x3CBCFC).music(156, 3, 5),
        // 7
        new Theme("STORM FRONT", "THUNDERHEAD", 1, "SAAWDVBG", 0.8, false, () -> new Sky(7, 0x101020, 0x384058,
                new int[]{0x282838, 0x484858, 0x6A6A7A}, false, 0))
                .weather(Weather.LIGHTNING, 0x6878A0).boss(Shape.SAUCER, 0x585868, 0xF8B800, 0xFCE0A8).music(146, 4, 9),
        // 8
        new Theme("CORAL DEPTHS", "ABYSS KRAKEN", 2, "SAWDMVGP", 0.5, false, () -> new Corridor(8, Corridor.Back.DEEPWATER,
                0x0A3868, 0x041838, Corridor.Wall.CORAL, new int[]{0xC85878, 0xF090A8, 0x803048, 0xF8B800, 0x3CBCFC}, 4, false, 0))
                .weather(Weather.BUBBLES, 0x88D0F0).boss(Shape.ORGANIC, 0x208080, 0xF878F8, 0xB8F818).music(118, 5, 3),
        // 9
        new Theme("FUNGAL MARSH", "SPORE QUEEN", 3, "SADMTKW", 0.5, true, () -> new Terrain(9,
                new int[]{0x4A5A28, 0x6A7A38, 0x303C18}, new int[]{0x3A5040, 0x283828, 0x6A8A50, 0xA0C070},
                new int[]{0x5A4A28, 0x7A6A38, 0x3A2A18}, Terrain.Mode.ISLANDS, 0.36, 16,
                deco(SPOTTED, 0x601830, 0xC03050, 0xF06080, 0x801838), deco(CANOPY, 0x182808, 0x386018, 0x588830, 0x203808)))
                .weather(Weather.SPORES, 0xB8F818).boss(Shape.ORGANIC, 0x507828, 0xD800CC, 0xB8F818).music(124, 7, 4),
        // 10
        new Theme("ASTEROID MAELSTROM", "ROCK BREAKER", 2, "RRRRASDWX", 0.7, false, () -> new Corridor(10, Corridor.Back.STARS,
                0, 0, Corridor.Wall.ROCK, null, 0, false, 0x8C6040))
                .boss(Shape.WEDGE, 0x8C6040, 0xF8B800, 0xF85800).music(150, 0, 6),
        // 11
        new Theme("IRON FOUNDRY", "FORGE GOLEM", 2, "TTKKGGSAD", 0.55, true, () -> new City(11, City.Style.FACTORY,
                new int[]{0x484848, 0x686868, 0x303030, 0xF85800, 0xF8B800, 0xFCFCFC}))
                .weather(Weather.EMBERS, 0xF8B800).boss(Shape.FORTRESS, 0x585050, 0xF85800, 0xF8B800).music(140, 1, 1),
        // 12
        new Theme("CRYSTAL CAVERNS", "PRISM WARDEN", 4, "SADMPWV", 0.6, false, () -> new Corridor(12, Corridor.Back.GRADIENT,
                0x100818, 0x281048, Corridor.Wall.CRYSTAL, new int[]{0x5838A8, 0x9878F8, 0x281860, 0xF878F8, 0xA4E4FC}, 5, false, 0))
                .weather(Weather.SPARKLE, 0xA4E4FC).boss(Shape.CRYSTAL, 0x7858D8, 0xA4E4FC, 0xF878F8).music(132, 3, 8),
        // 13
        new Theme("SUNSET ARCHIPELAGO", "TIDE REAVER", 0, "SAAVGTDW", 0.55, true, () -> new Terrain(13,
                new int[]{0x58B048, 0x88D060, 0x307828}, new int[]{0x2860A8, 0x184880, 0xF8B878, 0xFCE0A8},
                new int[]{0xFCD8A0, 0xE4C890, 0xAC7C00}, Terrain.Mode.ISLANDS, 0.58, 14,
                deco(PALM, 0x205818, 0x48A030, 0x80D050, 0x8C5C30), deco(BOULDER, 0x404040, 0x7C7C7C, 0xBCBCBC, 0)))
                .boss(Shape.WEDGE, 0x3060A0, 0xFCFCFC, 0xF8B800).music(138, 6, 5),
        // 14
        new Theme("NEBULA DRIFT", "NEBULA WRAITH", 4, "SAWPMVDG", 0.6, false, () -> new Corridor(14, Corridor.Back.NEBULA,
                0x601878, 0x107070, Corridor.Wall.ROCK, null, 0, false, 0))
                .weather(Weather.SPARKLE, 0xF878F8).boss(Shape.SAUCER, 0x6828A0, 0x3CBCFC, 0xF878F8).music(126, 5, 10),
        // 15
        new Theme("CIRCUIT CORE", "MAINFRAME", 4, "TTSAVPWXK", 0.6, true, () -> new City(15, City.Style.CIRCUIT,
                new int[]{0x104820, 0x186030, 0x083818, 0xC89838, 0xF8D878, 0xF83800}))
                .weather(Weather.SPARKLE, 0xB8F818).boss(Shape.FORTRESS, 0x208848, 0xC89838, 0xB8F818).music(160, 2, 3),
        // 16
        new Theme("BONE WASTES", "OSSUARY BEAST", 5, "SADGTKMX", 0.5, true, () -> new Terrain(16,
                new int[]{0xA89880, 0xC8B8A0, 0x786858}, new int[]{0x201810, 0x100808, 0x403020, 0x605040},
                new int[]{0x584838, 0x786858, 0x382818}, Terrain.Mode.RIVER, 1.0, 13,
                deco(SKULL, 0xFCF8F0, 0xD8D0B8, 0x302820, 0), deco(BOULDER, 0x483830, 0x786858, 0x988878, 0)))
                .weather(Weather.ASH, 0x9C9C9C).boss(Shape.CRAB, 0xD8D0B8, 0xA81000, 0xF83800).music(120, 7, 11),
        // 17
        new Theme("GAS GIANT SKIES", "SKY LEVIATHAN", 1, "SAWBPGDV", 0.75, false, () -> new Sky(17, 0xA85020, 0xE8A040,
                new int[]{0xC87838, 0xF8C878, 0xFCE0A8}, false, 0))
                .boss(Shape.WEDGE, 0x405888, 0xF8B800, 0x3CBCFC).music(144, 4, 2),
        // 18
        new Theme("ALIEN JUNGLE", "JUNGLE MANTIS", 4, "SADVTKWP", 0.5, true, () -> new Terrain(18,
                new int[]{0x401860, 0x602880, 0x281040}, new int[]{0x00C8A0, 0x008870, 0x60FCD8, 0xFCFCFC},
                new int[]{0x283848, 0x405868, 0x182028}, Terrain.Mode.RIVER, 1.1, 18,
                deco(CANOPY, 0x082018, 0x10A878, 0x60F0B0, 0x105838), deco(CRYSTAL, 0x082838, 0x1890B0, 0x60E0F8, 0xFCFCFC)))
                .weather(Weather.SPORES, 0x60FCD8).boss(Shape.CRAB, 0x6828A0, 0x60FCD8, 0x00C8A0).music(134, 0, 9),
        // 19
        new Theme("ORBITAL SHIPYARD", "DREADNOUGHT X", 0, "GGWASVBP", 0.7, false, () -> new Corridor(19, Corridor.Back.STARS,
                0, 0, Corridor.Wall.METAL, new int[]{0x3C3C50, 0x5C5C78, 0x202030, 0xF83800, 0x8888A0}, 4, true, 0x3080C8))
                .boss(Shape.WEDGE, 0x6C6C80, 0xF83800, 0x3CBCFC).music(152, 1, 6),
        // 20
        new Theme("ACID CANYON", "ACID SCORPION", 3, "SADMWVGB", 0.6, false, () -> new Corridor(20, Corridor.Back.GRADIENT,
                0x283808, 0x506818, Corridor.Wall.ROCK, new int[]{0x8C5C30, 0xB88050, 0x503018, 0xB8F818, 0x58D854}, 5, false, 0))
                .weather(Weather.RAIN, 0x88C040).boss(Shape.CRAB, 0x58A030, 0xF8B800, 0xB8F818).music(148, 2, 1),
        // 21
        new Theme("FROZEN COMET", "COMET HEART", 1, "RRSAWMDP", 0.7, false, () -> new Corridor(21, Corridor.Back.STARS,
                0, 0, Corridor.Wall.ICE, new int[]{0xA0D0F0, 0xE0F4FC, 0x5890C0, 0xFCFCFC, 0x3CBCFC}, 4, false, 0))
                .weather(Weather.SNOW, 0xA4E4FC).boss(Shape.CRYSTAL, 0x88C8F0, 0xFCFCFC, 0x3CBCFC).music(136, 5, 7),
        // 22
        new Theme("FLESH HIVE", "BROODMIND", 6, "DDMMSPBW", 0.55, false, () -> new Corridor(22, Corridor.Back.GRADIENT,
                0x400818, 0x200408, Corridor.Wall.FLESH, new int[]{0xA03040, 0xD86070, 0x601020, 0xF8B800, 0xFCE0A8}, 5, false, 0))
                .weather(Weather.SPORES, 0xD86070).boss(Shape.ORGANIC, 0xB03848, 0xF8B800, 0xF8B800).music(116, 7, 0),
        // 23
        new Theme("RUINED CAPITAL", "SIEGE ENGINE", 5, "TKGSADVB", 0.55, true, () -> new City(23, City.Style.RUINS,
                new int[]{0x585858, 0x787878, 0x383838, 0xF85800, 0xF8B800, 0xFCFCFC}))
                .weather(Weather.ASH, 0x7C7C7C).boss(Shape.FORTRESS, 0x606058, 0xF85800, 0xF83800).music(142, 3, 4),
        // 24
        new Theme("SOLAR CORONA", "SOLAR SERAPH", 6, "SAPWBRG", 0.7, false, () -> new Corridor(24, Corridor.Back.SUN,
                0xF8B800, 0xE45C10, Corridor.Wall.ROCK, null, 0, false, 0))
                .weather(Weather.EMBERS, 0xF8B800).boss(Shape.CRYSTAL, 0xE89030, 0xFCFCFC, 0xFCE0A8).music(158, 0, 8),
        // 25
        new Theme("DATA STREAM", "GHOST PROTOCOL", 4, "SAPVWXM", 0.8, false, () -> new Sky(25, 0x000000, 0x002010,
                null, true, 0x00A040))
                .weather(Weather.DATA, 0x00C850).boss(Shape.CRYSTAL, 0x208848, 0xB8F818, 0x60FCD8).music(166, 6, 10),
        // 26
        new Theme("QUANTUM RIFT", "RIFT ABERRATION", 4, "SAPMWDVB", 0.65, false, () -> new Corridor(26, Corridor.Back.RIFT,
                0x100820, 0x281050, Corridor.Wall.CRYSTAL, new int[]{0x302060, 0x6844FC, 0x100820, 0xD800CC, 0x3CBCFC}, 3, false, 0))
                .weather(Weather.SPARKLE, 0xD800CC).boss(Shape.ORGANIC, 0x5030B0, 0x3CBCFC, 0xD800CC).music(154, 4, 11),
        // 27
        new Theme("DARK FORTRESS", "OBSIDIAN KING", 6, "TTKGSADPB", 0.55, true, () -> new City(27, City.Style.FORTRESS,
                new int[]{0x303038, 0x484858, 0x1C1C24, 0xC02800, 0xF8B800, 0xFCFCFC}))
                .weather(Weather.EMBERS, 0xF85800).boss(Shape.FORTRESS, 0x302838, 0xF83800, 0xF83800).music(150, 7, 2),
        // 28
        new Theme("BLACK HOLE EDGE", "EVENT HORIZON", 5, "RRSAPWBV", 0.75, false, () -> new Corridor(28, Corridor.Back.BLACKHOLE,
                0xF8B800, 0xD85020, Corridor.Wall.ROCK, null, 0, false, 0))
                .boss(Shape.SAUCER, 0x383040, 0xF8B800, 0xD800CC).music(162, 2, 6),
        // 29
        new Theme("THE GAUNTLET", "GAUNTLET PRIME", 5, "SADVGWMBPX", 0.8, false, () -> new Corridor(29, Corridor.Back.STARS,
                0, 0, Corridor.Wall.METAL, new int[]{0x703434, 0xA85858, 0x401818, 0xF83800, 0xF8B800}, 5, true, 0))
                .weather(Weather.SPARKLE, 0xF83800).boss(Shape.WEDGE, 0x803030, 0xF8B800, 0xF83800).music(172, 1, 0),
        // 30
        new Theme("OMEGA THRONE", "OMEGA SOVEREIGN", 2, "SADVGTKWBPX", 0.6, true, () -> new City(30, City.Style.THRONE,
                new int[]{0x200C34, 0x2A1444, 0x140820, 0x7C5A10, 0xAC7C00, 0x5C4410}))
                .weather(Weather.SPARKLE, 0xF8B800).boss(Shape.WEDGE, 0x6030A0, 0xF8B800, 0xF8B800).music(180, 2, 3),
    };

    static Theme forSector(int sector) { return ALL[sector - 3]; }
}
