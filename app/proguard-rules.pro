# Правила R8 для Space.
# Сейчас дополнительных правил не нужно: Compose и Lottie приносят свои.
# Если после сборки release что-то перестанет работать из-за сжатия кода,
# правила «-keep» добавляются сюда.

# okio (приходит транзитивно с Lottie) ссылается на javax.annotation.Nullable,
# которого в Android SDK нет. R8 без этого правила падает на minifyReleaseWithR8.
-dontwarn javax.annotation.**
