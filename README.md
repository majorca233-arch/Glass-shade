# Glass Shade (этап 1)

LSPosed-модуль для SystemUI One UI 9 (проверено по SystemUI.apk сборки CP2A.260605.016.S938BXXUDDZJB).

Что делает сейчас:
- меняет кривую анимации размытия шторки на iOS-подобную (SecQpBlurController.makeAnimationAndRun);
- пишет в журнал LSPosed вызовы методов шторки (режим разведки), чтобы на следующем этапе точно подцепить пружинную анимацию и liquid glass.

Сборка без ПК: загрузить GlassShade.zip в репозиторий GitHub и добавить .github/workflows/build.yml.
