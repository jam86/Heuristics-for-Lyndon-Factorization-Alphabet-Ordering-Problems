#!/bin/bash

java -Xmx20000m -jar out/artifacts/processing_jar/processing.jar -threshold_out 'chapter 4/processing/processing 90 genomes/maxmin' -input 'chapter 4/new lyndon/out90-maxmin' -threads 12 &&
java -Xmx20000m -jar out/artifacts/processing_jar/processing.jar -threshold_out 'chapter 4/processing/processing 90 genomes/stdev' -input 'chapter 4/new lyndon/out90-stdev' -threads 12 &&
java -Xmx20000m -jar out/artifacts/processing_jar/processing.jar -threshold_out 'chapter 4/processing/processing 90 genomes/min' -input 'chapter 4/new lyndon/out90-min' -threads 12 

