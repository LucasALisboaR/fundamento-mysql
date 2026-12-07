services:
  mysql:
    image: mysql:8.2
    container_name: reserva-mysql
    environment:
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
    ports:
      - "3306:3306"
    volumes:
      - reserva-dados:/var/lib/mysql
      - ./docker/init:/docker-entrypoint-initdb.d

volumes:
  reserva-dados: