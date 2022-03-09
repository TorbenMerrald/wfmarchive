FROM openjdk:11

COPY build/distributions/uberJar /opt/wfmarchive

ARG var_sql_username
ARG var_sql_password
ARG var_sql_dbname
ARG var_sql_hostname
ARG var_sql_port

ENV SQL_USERNAME=$var_sql_username
ENV SQL_PASSWORD=$var_sql_password
ENV SQL_DBNAME=$var_sql_dbname
ENV SQL_HOSTNAME=$var_sql_hostname
ENV SQL_PORT=$var_sql_port

CMD java -Dapp.home=/opt/wfmarchive-home -jar /opt/wfmarchive/app-docker.jar