# Календарь на пружине

Здесь сохранены обложка, переплёт, сетка и анимация переворота на 360°. Каталог находится за пределами исходников Android и не входит в APK.

Чтобы восстановить этот вариант, из корня Android-проекта выполните команду ниже. Она заменит текущие `ActivityCalendarSheet.kt` и `ActivityCalendarView.kt` и вернёт два файла анимации. Сохраните локальные изменения этих файлов перед заменой.

```sh
cp archive/calendar-notebook/*.kt app/src/main/java/com/slouka/app/ui/screens/activity/
```

Оба варианта используют одну точку входа `ActivityCalendarSheet`, данные из `ActivityViewModel` и кэш Room.
