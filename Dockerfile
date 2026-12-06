FROM amazoncorretto:21-alpine-jdk
ARG JAR_FILE=build/libs/*.jar
COPY ${JAR_FILE} app.jar
# 운영 서버는 CPU가 매우 적다. ZGC의 동시 GC 스레드와 C2 컴파일이 요청 처리와 CPU를 다퉈 기동과 첫 호출이 수 초씩 걸렸다.
# 작은 힙에 맞는 SerialGC와 C1 컴파일만 쓴다. 트래픽이 늘어 최대 처리량이 필요해지면 TieredStopAtLevel을 빼고 다시 측정한다.
ENTRYPOINT ["java", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-jar", "/app.jar"]
