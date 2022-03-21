FROM openjdk:11

ADD build/distributions/uberJar /opt/wfmarchive

ARG SQL_USERNAME=sa
ARG SQL_PASSWORD=***REMOVED***
ARG SQL_DBNAME=wfmarchive
ARG SQL_HOSTNAME=sqlserver
ARG SQL_PORT=1433

ARG WEBPORT=5000

ENV SQL_USERNAME=${SQL_USERNAME}
ENV SQL_PASSWORD=${SQL_PASSWORD}
ENV SQL_DBNAME=${SQL_DBNAME}
ENV SQL_HOSTNAME=${SQL_HOSTNAME}
ENV SQL_PORT=${SQL_PORT}

CMD java -Dspring.profiles.active=docker -Dapp.home=/opt/wfmarchive-home -jar /opt/wfmarchive/app.jar


