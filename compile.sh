#!/bin/bash

# Скрипт для компиляции Java программы с JSON библиотекой

echo "Скачивание JSON библиотеки..."
mkdir -p lib
cd lib

if [ ! -f "json-20231013.jar" ]; then
    wget https://repo1.maven.org/maven2/org/json/json/20231013/json-20231013.jar
fi

cd ..

echo "Компиляция Java файлов..."
javac -cp ".:lib/json-20231013.jar" *.java

if [ $? -eq 0 ]; then
    echo "Компиляция успешна!"
    echo ""
    echo "Для запуска используйте:"
    echo "  java -cp ".:lib/json-20231013.jar" JsonPathFinder"
    echo "  java -cp ".:lib/json-20231013.jar" TextToJsonParser"
else
    echo "Ошибка компиляции!"
    exit 1
fi
