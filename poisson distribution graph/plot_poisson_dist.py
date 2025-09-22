#!/usr/bin/python3

import matplotlib.pyplot as plt
import json
import math

plt.rcParams['mathtext.fontset'] = 'custom'
plt.rcParams['mathtext.cal'] = 'MathJax_Main:italic'


# plot PDF from https://www.wolframalpha.com/input/?i=poisson+distribution
# u is 1..5, x is the x axis value, probability of finding that value in the distribution

data = {}
xy_by_u = {}

for u in range(1, 6):
	data[u] = {}
	ys = []
	xs = []
	for x in range(0, 13):
		y = (math.pow(math.e, -u) * math.pow(u, x)) / math.factorial(x)
		data[u][x] = y
		ys.append(y)
		xs.append(x)
	xy_by_u[u] = (xs, ys)

with open("poisson.json", "w") as f:
	json.dump(data, f, indent=4)


plt.clf()
i = 0
markers = ['.', '+', 'o', 'v', 'D', 'x']
for u, data in xy_by_u.items():
	xs, ys = data
	plt.plot(xs, ys, label="$\lambda = {}$".format(u), linestyle='-', marker=markers[i])
	i += 1

plt.xlabel("$\mathcal{k}$ - sample in distribution", fontsize=18)
plt.ylabel("Probability P(X = $\mathcal{k}$)", fontsize=18)
plt.legend()
plt.tight_layout()
plt.savefig("poisson.png", dpi=2000)
plt.close()

