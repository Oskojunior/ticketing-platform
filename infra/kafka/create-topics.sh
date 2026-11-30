#!/bin/bash
# Creates the Kafka topics the platform needs. Safe to run many times (--if-not-exists).
# Runs automatically as the one-shot `kafka-init` service in docker-compose.yml.
set -euo pipefail

BOOTSTRAP="${BOOTSTRAP_SERVER:-kafka:29092}"
TOPICS=/opt/kafka/bin/kafka-topics.sh

create_topic() {
  local name=$1 partitions=$2
  "$TOPICS" --bootstrap-server "$BOOTSTRAP" --create --if-not-exists \
    --topic "$name" --partitions "$partitions" --replication-factor 1
}

# Order events, keyed by orderId: all events of one order land in one partition, in order.
create_topic order.events 3
# Dead letter topic. Same partition count as the source, because Spring Kafka
# by default publishes a failed record to the same partition number in the DLT.
create_topic order.events.DLT 3

echo "Topics:"
"$TOPICS" --bootstrap-server "$BOOTSTRAP" --list
