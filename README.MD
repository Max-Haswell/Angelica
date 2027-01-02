# Angelica<img src="img/logo-readme.png" align="right">

<sup>🌐 **Русский** | [English](README_en.MD) | [Українська](README_uk.MD)</sup>

<sup>**[CurseForge](https://www.curseforge.com/minecraft/mc-mods/angelica) | [Modrinth](https://modrinth.com/mod/angelica)**</sup>

* Маленький Angle [sic], который поддерживает шейдеры и спасает ваш FPS от верной смерти — boubou
* Он тупоугольный или остроугольный? — Caedis
* Это милый уголок — mitchej123
* Ангел, который вытащит вас из ада OptiFine — Roadhog360

## Что внутри

* **Шейдеры** — обратный порт Iris и его улучшения
* **Местность (Terrain)** — Celeritas 2.6.5-GTNH с многопоточным построением чанков и сортировкой полупрозрачности
* **GL 3.3 core profile** с эмуляцией fixed-function pipeline на Java
* **Выбор рендерера** — OpenGL, SDL GPU (Vulkan/Metal/Direct3D 12) или нативный Vulkan
* **Батчинг и инстансинг** для сущностей, плиточных сущностей, предметов, частиц и погоды
* **Динамический свет**
* **Кэширование HUD**
* **Пользовательские шрифты и текстовые эффекты**
* **MCPatcher** — связанные текстуры (connected textures), пользовательские текстуры предметов, пользовательские цвета, случайные мобы, улучшенное небо
* **Встроенные** NotFine, зум, снижение FPS и размытие меню

## Статус

* OpenGL + местность на Celeritas — по умолчанию
* Шейдеры — общедоступны (Generally Available)
  * Основная цель совместимости — Complementary + Euphoria Patches
  * Sildurs, Seus и другие шейдеры могут работать
* Рендерер SDL GPU — экспериментальный
* Рендерер Vulkan — экспериментальный
* Функции MCPatcher — альфа
* Кэширование HUD — полустабильно

## Рендерер SDL GPU

Необязательно, по умолчанию используется OpenGL.

* Vulkan, Metal (macOS) и Direct3D 12 (Windows) через SDL3
* Требуется [LWJGL3ify](https://github.com/GTNewHorizons/lwjgl3ify/releases/) версии 3.0.25+
* Откатывается к OpenGL, если устройство создать не удалось
* Vulkan на macOS через KosmicKrisp (macOS 26+, Apple Silicon) или MoltenVK — из необязательного jar-файла `angelica-kosmickrisp` или `angelica-moltenvk`

## Рендерер Vulkan

Необязательный, по умолчанию выключен: выбирается в «Настройки видео > Рендерер».

* Рендерит напрямую через Vulkan, без прослойки SDL GPU
* Требует jar-файл `angelica-lwjgl-vulkan` в папке mods
* Требует [LWJGL3ify](https://github.com/GTNewHorizons/lwjgl3ify/releases/) 3.0.37+, и jar должен включать ту же версию LWJGL (3.4.3)
* На macOS дополнительно нужны KosmicKrisp (macOS 26+, Apple Silicon) или MoltenVK — в комплект не входят: добавьте jar `angelica-kosmickrisp` или `angelica-moltenvk`, либо установите один из них в системе
* Если запуститься не удалось — пробуется SDL GPU, затем OpenGL
* Протестирован в основном на Linux/AMD и OSX/M5; ограниченно на Windows 10 с картой AMD

## Core Profile

Цель — GL 3.3+ core profile.

* Эмуляция FFP через сгенерированные GLSL-шейдеры
* Эмуляция display lists
* Программные стеки матриц и управление состоянием через GLSM
* Преобразование GL_QUADS → GL_TRIANGLES
* Автоматическая трансформация шейдеров модов, использующих только compat-совместимые встроенные функции GLSL (`gl_ModelViewMatrix`, `texture2D` и т. д.)

# Необходимые зависимости

* [UniMixins](https://github.com/LegacyModdingMC/UniMixins/releases) >= 0.1.23
* [GTNHLib](https://github.com/GTNewHorizons/GTNHLib/releases) >= 0.11.19 (в сборке этого репозитория используется 0.12.21)
* ПРИМЕЧАНИЕ: некоторые моды не обязательны, но если они присутствуют, требуется конкретная версия — см. раздел «Минимальные версии» ниже.

# Минимальные версии (если присутствуют)

* [LWJGL3ify](https://github.com/GTNewHorizons/lwjgl3ify/releases/) 1.5.3+ (3.0.25+ для рендерера SDL GPU, 3.0.37+ для рендерера Vulkan)
* [Hodgepodge](https://github.com/GTNewHorizons/Hodgepodge/releases) 2.4.4+
* [ArchaicFix](https://www.curseforge.com/minecraft/mc-mods/archaicfix/files/all?page=1&pageSize=20) 0.7.0+
* [CodeChickenCore](https://github.com/GTNewHorizons/CodeChickenCore/releases) 1.2.0+ — ниже этой версии есть проблемы с потоками
* [Amazing Trophies](https://github.com/GTNewHorizons/Amazing-Trophies/releases) 1.2.2+

# Известные (временные) несовместимости

* Forge Relocation — сейчас не потокобезопасен; безопасен, если не используется
* ProjectRed Frames — сейчас не потокобезопасен; безопасен, если не используется

# Известные несовместимости

* FalseTweaks — пока не планируется (ищутся добровольцы) [может работать, если фактически отключить большую часть мода]
* RPLE — пока не планируется (ищутся добровольцы)
* LiteLoader — установите [LiteloaderLoader](https://github.com/Midnight145/LiteloaderLoader)

# Постоянные несовместимости

* OptiFine [отключён, исправление не планируется]
* FastCraft [отключён, исправление не планируется] — также не поддерживается `angelicafastcraftcompat`
* BetterFPS [отключён, исправление не планируется]
* OptimizationsAndTweaks [отключён, исправление не планируется]
* Neodymium — не тестировался, но совместимость маловероятна. (Мешинг чанков точно несовместим, другие функции могут работать в зависимости от конфигурации)
* SmoothFont — добавлена эквивалентная функциональность
* ClientFixer — используйте ресурс-пак, например [GTNH-FTI-Standard-Font](https://github.com/Eldrinn-Elantey/GTNH-FTI-Standard-Font)

# Сборка

* `./gradlew build`, `./gradlew test`
* Подпроекты: `glsm` (менеджер состояния, эмуляция FFP, бэкенды), `lwjgl3-backend`, `spirv-shader`, `gpu-common`, `sdl-gpu`, `vulkan`, `lwjgl-vulkan`, `tracy-client`, `moltenvk`, `kosmickrisp`
* Перед открытием PR прочтите [AI-политику](AI_POLICY.md)
* Этот форк публикует релизы обычными тегами вида `v1`, `v2`, … (без `.0.0`); пуш тега вида `v<number>` запускает сборку и публикацию релиза. Внутренняя версия мода при этом следует конвенции upstream `X.Y.Z`: тег `v36` даёт версию `36.0.0`, а файл в Assets называется `Angelica-36.0.0.jar`.

# Благодарности

* ShadersMod
  * Оригинальные ShadersMods: karyonix, sonic ether, id_miner, daxnitro
  * eigenraven, Caedis, glowredman и mitchej123 — за преобразование ASM в Mixin
  * eigenraven и vlaetansky — за то, что снова заставили оригинальный ShadersMod компилироваться
* ArchaicFix
  * Включает графические улучшения из [ArchaicFix](https://github.com/embeddedt/ArchaicFix/tree/4afb943751883b27a1f0aa7c5ba71698bc897e95) от embeddedt под лицензией [LGPL](https://github.com/embeddedt/ArchaicFix/blob/main/LICENSE.md)
* NotFine
  * Включает модифицированную версию [NotFine](https://github.com/jss2a98aj/NotFine/tree/a2652e24b5654f437fb7138f6d1f5e947a7d7125) от jss2a98aj под лицензией LGPL
* Iris Shaders
  * Команда [Iris](https://github.com/IrisShaders/Iris): coderbot, IMS212, Justsnoopy30, FoundationGames
  * Asek3 — за Forge-порт Iris [Oculus](https://github.com/Asek3/Oculus/tree/839ce8eca8cf0c4f6b7a1322b906e5c99125ca69)
  * Обратно портированный код под лицензией LGPL
* Sodium / Celeritas
  * JellySquid и команда CaffeineMC — за то, что вообще сделали Sodium
  * Embeddedt — за Celeritas, используемый под лицензией LGPL 3.0
* Reese's Sodium Options
  * FlashyReese — за [Reese's Sodium Options](https://github.com/FlashyReese/reeses-sodium-options/tree/aa4ea67047cf53e54976e93c6bb1ab5ba16b142b) под лицензией [MIT](https://github.com/FlashyReese/reeses-sodium-options/blob/aa4ea67047cf53e54976e93c6bb1ab5ba16b142b/LICENSE.txt)
* Neodymium
  * Makamys — за [Neodymium](https://github.com/makamys/Neodymium): различная функциональность Tessellator → Quad взята под лицензией LGPL 3
* MCPatcherForge
  * Оригинальный [MCPatcher](https://bitbucket.org/prupe/mcpatcher/src/master/): Paul Rupe
  * [Forge-версия](https://github.com/mist475/MCPatcherForge): Mist475 под LGPL 3.0, стандартные CTM-текстуры для стекла и книжных полок от DarkBum под CC-BY-SA
* HUDCaching
  * Создан [Moulberry](https://github.com/Moulberry/MCHUDCaching), обратно портирован из мода [Patcher](https://github.com/Sk1erLLC/Patcher) от Alexdoru под лицензией CC-BY-SA-NC 4.0
* Angelica
  * mitchej123, Omni, Makamys, Embeddedt, NanoLive, Caedis, Cardinalstar, Alexdoru, Eigenraven, mist475, Clepto, kurrycat — за помощь в запуске Angelica!
  * IMS, jss2a98aj, || dbp ||, roadhog360 — за советы и моральную поддержку
* Forge 1.12+
  * Некоторые файлы взяты из Minecraft Forge под лицензией LGPL 2.1 и помечены соответствующим образом
* FRAPI и Indigo
  * API построения моделей сильно вдохновлено API Fabric / скопировано из него; апстрим может использовать его под исходной лицензией Apache 2.0, см. LICENSE в `com.gtnewhorizons.angelica.models`
* Dynamic Lights
  * LambdAurora — за [LambDynamicLights](https://github.com/LambdAurora/LambDynamicLights) под лицензией MIT, и anthxnymc — за Forge-порт [DynamicLightsReforged](https://github.com/anthxnymc/DynamicLightsReforged), также под лицензией MIT
* Embeddedt и Ferri_Arnus — за [glsl-transformation-lib](https://github.com/TauMC/glsl-transformation-lib)
  * Также за работу над [Monocle](https://github.com/ferriarnus/Monocle), использовавшимся как референс при реализации glsl-transformation-lib
  * Код из glsl-transformation-lib и Monocle взят под их соответствующими лицензиями LGPL 3.0
* FalseTweaks
  * FalsePattern — за [FalseTweaks](https://github.com/falsepattern/falsetweaks): оптимизации рендера предметов взяты из FalseTweaks под лицензией LGPL 3.0
* Beddium
  * Ven и Falsepattern — за [Beddium](https://github.com/vfx-dev/Beddium): MinimapRenderer, SafeChunkTracker и некоторые отладочные команды адаптированы под лицензией LGPL 3.0
* [Mesa](https://gitlab.freedesktop.org/mesa/mesa) — код портирован и/или вдохновлён Mesa, под лицензией MIT
  * Аллокатор ID для display lists портирован из [util_idalloc](https://gitlab.freedesktop.org/mesa/mesa/-/blob/main/src/util/u_idalloc.c) (Copyright 2017 Valve Corporation)
  * Генерация вершинных шейдеров FFP вдохновлена ffvertex_prog.c (Copyright 2007 VMware, Inc.)
  * Генерация фрагментных шейдеров FFP вдохновлена ff_fragment_shader.c (Copyright 2007, 2009 VMware, Inc. / 2010-2011 Intel Corporation)
  * Оптимизация параметров тумана вдохновлена st_nir_lower_fog.c (Copyright 2023 Google LLC) и prog_statevars.c (Copyright 1999-2007 Brian Paul)
* Blur
  * tterrag — за [Blur](https://github.com/tterrag1098/Blur): размытие меню основано на Blur под лицензией MIT
* RGSS-фильтрация текстур местности
  * Indiesoft — за [defold-sharp-sprite](https://github.com/indiesoftby/defold-sharp-sprite), использовавшийся как референсная реализация под лицензией MIT
