# Docker pack - Message service

Put the files in your project like this (next to pom.xml):

    Dockerfile
    .dockerignore
    docker-compose.yml
    .env.example   -> copy to ".env" and write your Docker Hub username
    src/main/resources/application-docker.yml

Then, in the project folder:

    docker compose up -d --build
    docker compose ps
    docker compose logs -f message-service
    curl http://localhost:8084/actuator/health

Stop everything first in IntelliJ (port 8084) and stop any local MongoDB on 27017 if you get port errors.

Proof for the assignment (screenshots):
- docker compose ps  (3 containers, healthy)
- docker volume ls
- a conversation created in Postman, still there after: docker compose down && docker compose up -d   (never use -v)

Push to Docker Hub:

    docker login
    docker push YOUR_USER/message-service:1.0
