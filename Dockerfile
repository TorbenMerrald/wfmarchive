FROM openjdk:11

ADD build/distributions/uberJar /opt/wfmarchive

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

CMD java -Dspring.profiles.active=docker -Dapp.home=/opt/wfmarchive-home -jar /opt/wfmarchive/app.jar


