# VMess Client

Минимальный Android-клиент (Java) для серверов VMess на базе ядра Xray (libv2ray.aar из AndroidLibXrayLite).

- Вставьте ссылку `vmess://...` и нажмите «Подключить».
- Поддерживается: tcp, ws, grpc, httpupgrade; без шифрования транспорта или с TLS.
- `app/libs/libv2ray.aar` урезан до arm64-v8a и armeabi-v7a, geo-файлы удалены (в конфиге не используются). На эмуляторе x86 не запустится, тестируйте на телефоне.
- Логи в Logcat по тегу `VmessVpn`.

Источник ядра: https://github.com/2dust/AndroidLibXrayLite (лицензия LGPL-3.0).
