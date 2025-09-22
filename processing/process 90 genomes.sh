#!/bin/bash

java -Xmx20000m -jar out/artifacts/processing_jar/processing.jar -threshold_out '/home/lily/chapter 4/processing/processing 90 genomes/maxmin' -input '/home/lily/chapter 4/new lyndon/out90-maxmin' -threads 12 &&
java -Xmx20000m -jar out/artifacts/processing_jar/processing.jar -threshold_out '/home/lily/chapter 4/processing/processing 90 genomes/stdev' -input '/home/lily/chapter 4/new lyndon/out90-stdev' -threads 12 &&
java -Xmx20000m -jar out/artifacts/processing_jar/processing.jar -threshold_out '/home/lily/chapter 4/processing/processing 90 genomes/min' -input '/home/lily/chapter 4/new lyndon/out90-min' -threads 12 

