$env:DATABASE_URL = "jdbc:postgresql://<host>/<db>?sslmode=require"
$env:DATABASE_USERNAME = "your_db_user"
$env:DATABASE_PASSWORD = "your_db_password"
$env:JWT_SECRET = "replace-with-at-least-32-character-secret-key"
$env:SWIGGY_CLIENT_ID = "your_swiggy_client_id"
$env:GEMINI_API_KEY = "your_gemini_api_key"
$env:TOKEN_ENCRYPTION_KEY = "replace-with-strong-encryption-passphrase"
$env:TOKEN_ENCRYPTION_SALT = "0123456789abcdef" # Hex-encoded salt

.\mvnw.cmd spring-boot:run