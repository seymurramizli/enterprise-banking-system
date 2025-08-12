#!/bin/bash

# kafka-setup/init-topics.sh
# Script to create Kafka topics on startup

echo "=== Starting Kafka Topic Creation Script ==="

# Configuration
BOOTSTRAP_SERVER="kafka:9092"
PARTITIONS=1
REPLICATION_FACTOR=1

# Function to create a topic safely
create_topic() {
  local topic_name=$1
  echo "Creating topic: $topic_name"

  # Check if topic already exists
  if kafka-topics --bootstrap-server $BOOTSTRAP_SERVER --list | grep -q "^${topic_name}$"; then
    echo "  -> Topic '$topic_name' already exists. Skipping."
    return 0
  fi

  # Create the topic
  kafka-topics --create \
    --topic "$topic_name" \
    --bootstrap-server $BOOTSTRAP_SERVER \
    --partitions $PARTITIONS \
    --replication-factor $REPLICATION_FACTOR

  if [ $? -eq 0 ]; then
    echo "  -> Topic '$topic_name' created successfully."
  else
    echo "  -> Failed to create topic '$topic_name'."
    return 1
  fi
}

# --- Create Required Topics ---

echo "Creating required topics..."

create_topic "customer-created"
create_topic "account-created"
create_topic "transfer-completed"
create_topic "customer-status-updated"
create_topic "kyc-verified"

echo "=== Topic Creation Script Finished ==="