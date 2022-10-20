FROM tomcat:9.0.68-jre17-temurin-jammy

COPY /build/distributions/war/app.war /usr/local/tomcat/webapps/
COPY /modules/core/src/dk/bpas/wfmarchive/*.properties /opt/app_home/

# set CATALINA_OPTS env variable to point to logback config file and app home directory
ENV CATALINA_OPTS="-Dspring.profiles.active=docker -Dapp.home=/opt/wfmarchive-home"

ARG SQL_USERNAME
ARG SQL_PASSWORD
ARG SQL_DBNAME
ARG SQL_HOSTNAME
ARG SQL_PORT

ENV SQL_USERNAME ${SQL_USERNAME}
ENV SQL_PASSWORD ${SQL_PASSWORD}
ENV SQL_DBNAME ${SQL_DBNAME}
ENV SQL_HOSTNAME ${SQL_HOSTNAME}
ENV SQL_PORT ${SQL_PORT}

EXPOSE 8080

CMD ["catalina.sh", "run"]


