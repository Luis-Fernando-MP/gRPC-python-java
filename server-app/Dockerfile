FROM python:3.12-slim-trixie

RUN apt-get update && apt-get install -y --no-install-recommends curl ca-certificates

# Download the latest installer
ADD https://astral.sh/uv/0.8.15/install.sh /uv-installer.sh

RUN sh /uv-installer.sh && rm /uv-installer.sh

ENV PATH="/root/.local/bin/:$PATH"

WORKDIR /home/app/server

COPY pyproject.toml uv.lock ./

RUN uv sync --locked

COPY . .

EXPOSE 4321

CMD ["uv", "run", "main.py"]
