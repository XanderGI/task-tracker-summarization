# Task Tracker Summarization

Готовит текст ежедневного отчёта через Gemini API. Из топика `SUMMARIZATION_REQUESTS` сервис получает `requestId` и два списка задач — завершённые и незавершённые. По ним он формирует запрос к Gemini.

Результат возвращается планировщику в `SUMMARIZATION_RESPONSES` с тем же `requestId`. Успешный ответ содержит статус `OK` и текст. При ошибке запроса или если Gemini вернул пустой ответ, сервис публикует `ERROR` с `text: null`.

Сервис написан на Java 17 и Spring Boot. Для обмена с планировщиком используется Kafka, для вызова Gemini — `RestClient`.

## Запуск

Сервис запускается в составе Task Tracker. Docker Compose и инструкция запуска всего проекта находятся в [`task-tracker-deploy`](https://github.com/XanderGI/task-tracker-deploy#полный-стек).

Для запуска из IDE нужны Kafka (`localhost:9094`) и доступ к Gemini API. Передайте в окружение `GEMINI_MODEL` и `GEMINI_API_KEY`.