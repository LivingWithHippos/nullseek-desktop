# makensis and zip for the Windows package, built once by build-windows.sh
ARG BASE=debian:13-slim
FROM ${BASE}
RUN apt-get update \
    && apt-get install -y --no-install-recommends nsis zip \
    && rm -rf /var/lib/apt/lists/*
