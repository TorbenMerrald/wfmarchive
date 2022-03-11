FROM openjdk:11

COPY ../build/distributions/uberJar /opt/wfmarchive
COPY ../etc/local.app.properties /opt/wfmarchive-home/local.app.properties

CMD java -Dapp.home=/opt/wfmarchive-home -jar /opt/wfmarchive/app.jar