# VLESS Client

Каркас Android-приложения (Java): ввод ссылки vless://, парсер, генерация конфига sing-box, VpnService.
Вместо ядра стоит StubCoreRunner (пишет конфиг в Logcat, тег StubCore). Реальный туннель появится после подключения libbox.aar.
