# Live coding environment for Data Engineer position

### Для выполнения задания нужно:
1. Машина с установленным и рабочим Docker
2. JDK 16 + IDE для работы с Java-проектами
3. Gradle >= 7.1.1 (или можно использовать gradle-wrapper (`./gradlew`) из репозитория)
4. Клиент к базе PostgreSQL

Чтобы проверить, что среда работает, выполните:
```shell
gradle clean test --tests EnvironmentSetupTest --info
```

### Задание
1. Дописать следующие классы `com.exness.livecoding.models.Tick`, 
   `com.exness.livecoding.models.Trade` для десериализации json,
   так что бы выполнялись тесты:
    ```shell
    gradle test --tests com.exness.livecoding.models.TickTest
    gradle test --tests com.exness.livecoding.models.TradeTest
    ```
   * Примеры json находятся в тестах, либо их можно увидеть в логах при запуске теста `EnvironmentSetupTest`.
   * Класс должен реализовать getter'ы для всех полей. 
   * Можно использовать `lombok`.
2. Написать kafka consumer, который принимает и десериализует json в POJO-объекты
   реализованные в п.1