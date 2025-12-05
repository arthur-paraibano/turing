@ECHO OFF
java -Dloader.path=%~dp0libs -Dturing.url=http://localhost:2700 -Dturing.apiKey=3653b4c31f544931b862f2d75 -Dturing.connector.plugin=com.viglet.turing.connector.plugin.webcrawler.TurWCPlugin -Dturing.connector.cron="*/60 * * * * *" -jar turing-connector.jar
