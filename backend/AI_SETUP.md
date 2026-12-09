# SALOMATI AI — подключение онлайн-помощника

Экран «Первая помощь» сначала отправляет описание симптомов на backend
(`POST /api/first-aid/ai`). Backend обращается к языковой модели и возвращает
готовую пошаговую инструкцию. Если AI недоступен или ключ не настроен,
приложение автоматически показывает офлайн-инструкции.

## Вариант 1. Google Gemini (есть бесплатный тариф)

1. Откройте https://aistudio.google.com/apikey
2. Создайте API-ключ.
3. На Render → ваш backend → **Environment** добавьте:

```
GEMINI_API_KEY=ваш_ключ
```

Больше ничего настраивать не нужно. По умолчанию используется модель
`gemini-2.5-flash`.

При необходимости модель можно сменить:

```
SALOMATI_GEMINI_MODEL=gemini-flash-latest
```

## Вариант 2. Любой OpenAI-совместимый API

Подходит OpenAI, OpenRouter, Groq, Together и другие.

На Render добавьте:

```
SALOMATI_AI_API_KEY=ваш_ключ
SALOMATI_AI_BASE_URL=https://api.openai.com/v1
SALOMATI_AI_MODEL=gpt-4o-mini
```

Примеры:

| Провайдер | BASE_URL | MODEL |
|---|---|---|
| OpenAI | `https://api.openai.com/v1` | `gpt-4o-mini` |
| OpenRouter | `https://openrouter.ai/api/v1` | `openai/gpt-4o-mini` |
| Groq | `https://api.groq.com/openai/v1` | `llama-3.3-70b-versatile` |

## Проверка

После деплоя:

```bash
curl -X POST https://salomati-backend.onrender.com/api/first-aid/ai \
  -H "Content-Type: application/json" \
  -d "{\"text\":\"у человека сильная головная боль и тошнота\",\"language\":\"ru\"}"
```

Ожидаемый ответ:

```json
{
  "ok": true,
  "source": "ai",
  "title": "Головная боль и тошнота",
  "summary": "...",
  "category": "ai",
  "emergency": false,
  "question": "...",
  "yesIsDanger": true,
  "dangerNote": "...",
  "steps": ["...", "..."]
}
```

Если ключ не задан, сервер вернёт `503`, а приложение покажет офлайн-инструкцию.

## Ограничения

- Запросы ограничены 12 в минуту с одного IP.
- Текст пользователя ограничен 1000 символами.
- Модель не ставит диагноз и не назначает лекарства, но её ответы всё равно
  не заменяют врача.
- При угрозе жизни приложение всегда предлагает позвонить 103.
