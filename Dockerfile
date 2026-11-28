FROM eclipse-temurin:17-jdk

WORKDIR /app

COPY src/StoreServer.java .
COPY public ./public

RUN javac --add-modules jdk.httpserver StoreServer.java

EXPOSE 8080

CMD ["sh", "-c", "java --add-modules jdk.httpserver StoreServer"]
