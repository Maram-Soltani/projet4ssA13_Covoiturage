import json
import logging
import os
import threading

import pika
from sqlalchemy.exc import IntegrityError

from .database import SessionLocal
from .models import Utilisateur, ProcessedReputationEvent

log = logging.getLogger("reputation-consumer")

RABBITMQ_HOST = os.getenv("RABBITMQ_HOST", "localhost")
RABBITMQ_PORT = int(os.getenv("RABBITMQ_PORT", "5672"))
RABBITMQ_USER = os.getenv("RABBITMQ_USER", "team")
RABBITMQ_PASSWORD = os.getenv("RABBITMQ_PASSWORD", "team")

QUEUE_NAME = "utilisateur.reputation.queue"

connection = None
channel = None
consumer_thread = None


def process_message(body):
    data = json.loads(body.decode("utf-8"))

    event_id = data.get("eventId") or data.get("event_id")
    conducteur_id = data.get("conducteurId") or data.get("conducteur_id")

    if not event_id or conducteur_id is None:
        raise ValueError("eventId ou conducteurId manquant")

    db = SessionLocal()

    try:
        existing = db.get(ProcessedReputationEvent, str(event_id))

        if existing:
            log.info("Event deja traite: %s", event_id)
            return

        user = db.get(Utilisateur, int(conducteur_id))

        if not user:
            raise ValueError(f"Conducteur introuvable: {conducteur_id}")

        user.reputation = max(0, user.reputation - 5)

        db.add(ProcessedReputationEvent(
            event_id=str(event_id),
            conducteur_id=int(conducteur_id)
        ))

        db.commit()

        log.info(
            "Reputation conducteur %s mise a jour: %s",
            conducteur_id,
            user.reputation
        )

    except IntegrityError:
        db.rollback()
        log.info("Event deja enregistre: %s", event_id)

    except Exception:
        db.rollback()
        raise

    finally:
        db.close()


def callback(ch, method, properties, body):
    try:
        process_message(body)
        ch.basic_ack(delivery_tag=method.delivery_tag)

    except (ValueError, json.JSONDecodeError) as e:
        log.error("Message invalide: %s", e)
        ch.basic_reject(
            delivery_tag=method.delivery_tag,
            requeue=False
        )

    except Exception:
        log.exception("Erreur traitement message")
        ch.basic_nack(
            delivery_tag=method.delivery_tag,
            requeue=True
        )


def consume():
    global connection, channel

    credentials = pika.PlainCredentials(
        RABBITMQ_USER,
        RABBITMQ_PASSWORD
    )

    parameters = pika.ConnectionParameters(
        host=RABBITMQ_HOST,
        port=RABBITMQ_PORT,
        virtual_host="/",
        credentials=credentials,
        heartbeat=60
    )

    connection = pika.BlockingConnection(parameters)
    channel = connection.channel()

    channel.queue_declare(
        queue=QUEUE_NAME,
        durable=True
    )

    channel.basic_qos(prefetch_count=1)

    channel.basic_consume(
        queue=QUEUE_NAME,
        on_message_callback=callback
    )

    log.info("Consumer demarre sur %s", QUEUE_NAME)
    channel.start_consuming()


def start_consumer():
    global consumer_thread

    consumer_thread = threading.Thread(
        target=consume,
        daemon=True
    )
    consumer_thread.start()


def stop_consumer():
    global connection, channel

    if connection and connection.is_open and channel and channel.is_open:
        connection.add_callback_threadsafe(channel.stop_consuming)