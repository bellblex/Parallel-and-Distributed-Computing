import matplotlib.pyplot as plt
import numpy as np

dims = [1024, 1536, 2048, 2560, 3072]

# ─── GFLOPS (average of 6 runs) ────────────────────────────────────────────────

parallel_mult_gflops = [
    np.mean([3.14805, 3.07282, 3.0768,  3.0639,  3.11589, 3.12246]),
    np.mean([3.02415, 3.01027, 3.01802, 3.02596, 3.03296, 3.01445]),
    np.mean([2.62126, 2.59064, 2.59267, 2.59015, 2.6247,  2.58977]),
    np.mean([1.95041, 1.96819, 1.95373, 1.95832, 1.95513, 1.94861]),
    np.mean([1.77708, 1.79006, 1.78539, 1.80908, 1.77647, 1.78302]),
]

parallel_line_gflops = [
    np.mean([12.1576, 16.0575, 15.9604, 14.6234, 16.2822, 14.3583]),
    np.mean([17.0889, 16.8574, 16.6752, 17.1662, 16.5104, 16.7463]),
    np.mean([13.0388, 13.1416, 13.1583, 12.8732, 11.6016, 12.9913]),
    np.mean([12.2513, 12.4212, 12.3538, 12.4635, 12.3375, 12.2112]),
    np.mean([12.2246, 12.2642, 12.2265, 12.2165, 12.2088, 12.2294]),
]

v1_sol1_gflops = [
    np.mean([3.0077,  3.04869, 3.06346, 3.09847, 3.16318, 3.0608 ]),
    np.mean([3.01173, 3.02486, 3.01791, 3.01832, 3.00593, 3.02907]),
    np.mean([2.62936, 2.56853, 2.60456, 2.60776, 2.43175, 2.58921]),
    np.mean([1.94062, 1.94432, 1.95284, 1.95963, 1.95811, 1.95154]),
    np.mean([1.77304, 1.80567, 1.79625, 1.78117, 1.79713, 1.7915 ]),
]

v1_sol2_gflops = [
    np.mean([0.781132, 0.735851, 0.751647, 0.732488, 0.727661, 0.78948]),
    np.mean([1.00043,  0.990714, 0.995084, 0.987505, 0.994635, 1.00256]),
    np.mean([1.01615,  1.02252,  1.01161,  1.01109,  1.01524,  1.01833]),
    np.mean([1.03788,  1.04088,  1.03787,  1.04151,  1.04348,  1.03994]),
    np.mean([0.814993, 0.827187, 0.822325, 0.828829, 0.839479, 0.832951]),
]

v2_parallel_gflops = [
    np.mean([14.5556, 16.7862, 16.5085, 15.43,   16.378,  14.8608]),
    np.mean([16.1761, 16.1817, 17.2851, 16.3412, 16.1216, 16.469 ]),
    np.mean([13.1825, 12.8587, 12.0373, 12.9687, 12.7732, 13.3452]),
    np.mean([12.2,    12.2438, 12.3052, 12.3085, 12.1821, 12.2047]),
    np.mean([12.1568, 12.0884, 12.1013, 12.1342, 12.0549, 11.7763]),
]

v2_simd_gflops = [
    np.mean([0.801715, 0.818682, 0.825666, 0.842601, 0.849026, 0.837441]),
    np.mean([1.21268,  1.21596,  1.22001,  1.17793,  1.19339,  1.20465 ]),
    np.mean([1.52915,  1.55208,  1.53117,  1.56722,  1.54693,  1.54198 ]),
    np.mean([1.85965,  1.88035,  1.87081,  1.86681,  1.85065,  1.86511 ]),
    np.mean([2.18787,  2.17099,  2.18296,  2.18662,  2.18296,  2.15954 ]),
]

v2_collapse_gflops = [
    np.mean([1.56372, 1.56481, 1.57056, 1.57726, 1.57482, 1.57652]),
    np.mean([1.57775, 1.57564, 1.58253, 1.57986, 1.58055, 1.58161]),
    np.mean([1.57719, 1.57716, 1.57692, 1.57736, 1.57724, 1.57764]),
    np.mean([1.57591, 1.57569, 1.57547, 1.57543, 1.57614, 1.5762 ]),
    np.mean([1.5762,  1.57581, 1.57595, 1.57616, 1.57582, 1.57628]),
]

# ─── SPEEDUP (average of 6 runs) ───────────────────────────────────────────────

parallel_mult_speedup = [
    np.mean([4.611918, 4.549984, 4.501146, 4.461941, 4.545251, 4.560497]),
    np.mean([4.799406, 4.719481, 4.751655, 4.755113, 4.826461, 4.709359]),
    np.mean([4.559784, 4.394677, 4.574485, 4.445904, 4.550452, 4.542303]),
    np.mean([4.399854, 4.477617, 4.538560, 4.522934, 4.476242, 4.444346]),
    np.mean([4.640106, 4.434908, 4.534717, 4.606934, 4.680918, 4.606278]),
]

parallel_line_speedup = [
    np.mean([2.868873, 3.630955, 3.990583, 3.228991, 4.067480, 3.529365]),
    np.mean([4.126757, 4.036340, 4.024498, 4.069212, 3.965001, 3.969459]),
    np.mean([3.499727, 3.498455, 3.633273, 3.449548, 3.235903, 3.541042]),
    np.mean([3.447080, 3.430817, 3.450074, 3.463976, 3.468423, 3.395485]),
    np.mean([3.508002, 3.489320, 3.501015, 3.476071, 3.498659, 3.654159]),
]

v1_sol1_speedup = [
    np.mean([4.466390, 4.479576, 4.523459, 4.542966, 4.665555, 4.504782]),
    np.mean([4.709559, 4.829887, 4.742628, 4.710796, 4.685606, 4.798953]),
    np.mean([4.593387, 4.421081, 4.564460, 4.591620, 4.335417, 4.681583]),
    np.mean([4.406712, 4.455895, 4.746070, 4.433364, 4.565327, 4.469501]),
    np.mean([4.638065, 4.560822, 4.789711, 5.263357, 4.636652, 4.556095]),
]

v1_sol2_speedup = [
    np.mean([1.214427, 1.146952, 1.133036, 1.131978, 1.082244, 1.217905]),
    np.mean([1.624541, 1.599917, 1.618892, 1.606930, 1.651386, 1.676050]),
    np.mean([1.972390, 1.845407, 1.876474, 1.888355, 1.861694, 1.818756]),
    np.mean([2.525446, 2.444760, 2.537130, 2.702270, 2.481469, 2.667957]),
    np.mean([2.262247, 2.232640, 2.210541, 2.262017, 2.291314, 2.291209]),
]

v2_parallel_speedup = [
    np.mean([3.258837, 3.892129, 4.010424, 3.478653, 3.702219, 3.694589]),
    np.mean([3.689243, 3.757030, 3.938155, 3.951836, 3.823826, 3.874652]),
    np.mean([3.536076, 3.603308, 3.154853, 3.436915, 3.368910, 3.513225]),
    np.mean([3.331570, 3.410980, 3.369824, 3.367115, 3.385238, 3.376247]),
    np.mean([3.478583, 3.421307, 3.445973, 3.458989, 3.421195, 3.347144]),
]

v2_simd_speedup = [
    np.mean([0.137291, 0.146121, 0.148400, 0.145162, 0.153784, 0.149876]),
    np.mean([0.231976, 0.215686, 0.220080, 0.222580, 0.213413, 0.220031]),
    np.mean([0.343601, 0.349693, 0.343647, 0.352603, 0.348639, 0.344732]),
    np.mean([0.438646, 0.443965, 0.440729, 0.447516, 0.436073, 0.439935]),
    np.mean([0.512531, 0.509589, 0.516581, 0.515388, 0.506963, 0.509797]),
]

v2_collapse_speedup = [
    np.mean([3.957948, 3.968551, 3.979208, 3.990658, 3.990877, 3.985398]),
    np.mean([4.004554, 3.998352, 4.016332, 4.008981, 4.012103, 4.013207]),
    np.mean([4.001414, 4.000716, 4.000285, 4.000496, 3.998953, 4.001965]),
    np.mean([4.013315, 4.012576, 4.011931, 4.012578, 4.014374, 4.015027]),
    np.mean([4.014000, 4.011197, 4.010638, 4.012233, 4.008990, 4.012603]),
]

# ─── EFFICIENCY (average of 6 runs) ────────────────────────────────────────────

parallel_mult_eff = [
    np.mean([1.152980, 1.137496, 1.125287, 1.115485, 1.136313, 1.140124]),
    np.mean([1.199851, 1.179870, 1.187914, 1.188778, 1.206615, 1.177340]),
    np.mean([1.139946, 1.098669, 1.143621, 1.111476, 1.137613, 1.135576]),
    np.mean([1.099963, 1.119404, 1.134640, 1.130733, 1.119060, 1.111086]),
    np.mean([1.160027, 1.108727, 1.133679, 1.151734, 1.170229, 1.151569]),
]

parallel_line_eff = [
    np.mean([0.717218, 0.907739, 0.997646, 0.807248, 1.016870, 0.882341]),
    np.mean([1.031689, 1.009085, 1.006125, 1.017303, 0.991250, 0.992365]),
    np.mean([0.874932, 0.874614, 0.908318, 0.862387, 0.808976, 0.885261]),
    np.mean([0.861770, 0.857704, 0.862519, 0.865994, 0.867106, 0.848871]),
    np.mean([0.877001, 0.872330, 0.875254, 0.869018, 0.874665, 0.913540]),
]

v1_sol1_eff = [
    np.mean([1.116597, 1.119894, 1.130865, 1.135742, 1.166389, 1.126195]),
    np.mean([1.177390, 1.207472, 1.185657, 1.177699, 1.171402, 1.199738]),
    np.mean([1.148347, 1.105270, 1.141115, 1.147905, 1.083854, 1.170396]),
    np.mean([1.101678, 1.113974, 1.186518, 1.108341, 1.141332, 1.117375]),
    np.mean([1.159516, 1.140205, 1.197428, 1.315839, 1.159163, 1.139024]),
]

v1_sol2_eff = [
    np.mean([0.303607, 0.286738, 0.283259, 0.282995, 0.270561, 0.304476]),
    np.mean([0.406135, 0.399979, 0.404723, 0.401733, 0.412846, 0.419012]),
    np.mean([0.493097, 0.461352, 0.469118, 0.472089, 0.465424, 0.454689]),
    np.mean([0.631361, 0.611190, 0.634282, 0.675567, 0.620367, 0.666989]),
    np.mean([0.565562, 0.558160, 0.552635, 0.565504, 0.572829, 0.572802]),
]

v2_parallel_eff = [
    np.mean([0.814709, 0.973032, 1.002606, 0.869663, 0.925555, 0.923647]),
    np.mean([0.922311, 0.939258, 0.984539, 0.987959, 0.955957, 0.968663]),
    np.mean([0.884019, 0.900827, 0.788713, 0.859229, 0.842227, 0.878306]),
    np.mean([0.832892, 0.852745, 0.842456, 0.841779, 0.846310, 0.844062]),
    np.mean([0.869646, 0.855327, 0.861493, 0.864747, 0.855299, 0.836786]),
]

v2_simd_eff = [
    np.mean([0.034323, 0.036530, 0.037100, 0.036290, 0.038446, 0.037469]),
    np.mean([0.057994, 0.053922, 0.055020, 0.055645, 0.053353, 0.055008]),
    np.mean([0.085900, 0.087423, 0.085912, 0.088151, 0.087160, 0.086183]),
    np.mean([0.109661, 0.110991, 0.110182, 0.111879, 0.109018, 0.109984]),
    np.mean([0.128133, 0.127397, 0.129145, 0.128847, 0.126741, 0.127449]),
]

v2_collapse_eff = [
    np.mean([0.989487, 0.992138, 0.994802, 0.997664, 0.997719, 0.996350]),
    np.mean([1.001139, 0.999588, 1.004083, 1.002245, 1.003026, 1.003302]),
    np.mean([1.000353, 1.000179, 1.000071, 1.000124, 0.999738, 1.000491]),
    np.mean([1.003329, 1.003144, 1.002983, 1.003145, 1.003593, 1.003757]),
    np.mean([1.002660, 1.002799, 1.002248, 1.003058, 1.002248, 1.003151]),
]

plt.rcParams.update({'font.size': 11, 'figure.dpi': 150})

# ─── GRAPH 1: GFLOPS - Version 1 (Simple paralelo) ─────────────────────────
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(dims, parallel_mult_gflops, 'o-',  color='tab:blue',   label='Our Implementation')
ax.plot(dims, v1_sol1_gflops,       's--', color='tab:green',  label='Incomplete Solution 1 (omp parallel for on i)')
ax.plot(dims, v1_sol2_gflops,       '^-',  color='tab:red',    label='Incomplete Solution 2 (omp parallel + omp for on k)')
ax.set_xlabel('Dimension')
ax.set_ylabel('GFLOPS')
ax.set_title('GFLOPS — Version 1: Parallel Simple Matrix Multiplication')
ax.legend(fontsize=9)
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph_part2_gflops_v1_simple.png')
plt.close()
print("Saved graph_part2_gflops_v1_simple.png")

# ─── GRAPH 2: GFLOPS - Version 2 (Line paralelo) ───────────────────────────
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(dims, parallel_line_gflops, 'o-',  color='tab:blue',   label='Our Implementation')
ax.plot(dims, v2_parallel_gflops,   's--', color='tab:green',  label='Parallel (omp parallel for on i)')
ax.plot(dims, v2_simd_gflops,       '^-',  color='tab:red',    label='Parallel + SIMD')
ax.plot(dims, v2_collapse_gflops,   'D--', color='tab:purple', label='Parallel + collapse(2) + atomic')
ax.set_xlabel('Dimension')
ax.set_ylabel('GFLOPS')
ax.set_title('GFLOPS — Version 2: Parallel Line Matrix Multiplication')
ax.legend(fontsize=9)
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph_part2_gflops_v2_line.png')
plt.close()
print("Saved graph_part2_gflops_v2_line.png")

# ─── GRAPH 3: Speedup - Version 1 ──────────────────────────────────────────
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(dims, parallel_mult_speedup, 'o-',  color='tab:blue',  label='Our Implementation')
ax.plot(dims, v1_sol1_speedup,       's--', color='tab:green', label='Incomplete Solution 1')
ax.plot(dims, v1_sol2_speedup,       '^-',  color='tab:red',   label='Incomplete Solution 2')
ax.axhline(y=4, color='gray', linestyle=':', label='Ideal Speedup (4)')
ax.set_xlabel('Dimension')
ax.set_ylabel('Speedup')
ax.set_title('Speedup — Version 1: Parallel Simple Matrix Multiplication')
ax.legend(fontsize=9)
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph_part2_speedup_v1_simple.png')
plt.close()
print("Saved graph_part2_speedup_v1_simple.png")

# ─── GRAPH 4: Speedup - Version 2 ──────────────────────────────────────────
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(dims, parallel_line_speedup, 'o-',  color='tab:blue',   label='Our Implementation')
ax.plot(dims, v2_parallel_speedup,   's--', color='tab:green',  label='Parallel (omp parallel for on i)')
ax.plot(dims, v2_simd_speedup,       '^-',  color='tab:red',    label='Parallel + SIMD')
ax.plot(dims, v2_collapse_speedup,   'D--', color='tab:purple', label='Parallel + collapse(2) + atomic')
ax.axhline(y=4, color='gray', linestyle=':', label='Ideal Speedup (4)')
ax.set_xlabel('Dimension')
ax.set_ylabel('Speedup')
ax.set_title('Speedup — Version 2: Parallel Line Matrix Multiplication')
ax.legend(fontsize=9)
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph_part2_speedup_v2_line.png')
plt.close()
print("Saved graph_part2_speedup_v2_line.png")

# ─── GRAPH 5: Efficiency - Version 1 ───────────────────────────────────────
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(dims, parallel_mult_eff, 'o-',  color='tab:blue',  label='Our Implementation')
ax.plot(dims, v1_sol1_eff,       's--', color='tab:green', label='Incomplete Solution 1')
ax.plot(dims, v1_sol2_eff,       '^-',  color='tab:red',   label='Incomplete Solution 2')
ax.axhline(y=1, color='gray', linestyle=':', label='Ideal Efficiency (1.0)')
ax.set_xlabel('Dimension')
ax.set_ylabel('Efficiency')
ax.set_title('Efficiency — Version 1: Parallel Simple Matrix Multiplication')
ax.legend(fontsize=9)
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph_part2_efficiency_v1_simple.png')
plt.close()
print("Saved graph_part2_efficiency_v1_simple.png")

# ─── GRAPH 6: Efficiency - Version 2 ───────────────────────────────────────
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(dims, parallel_line_eff, 'o-',  color='tab:blue',   label='Our Implementation')
ax.plot(dims, v2_parallel_eff,   's--', color='tab:green',  label='Parallel (omp parallel for on i)')
ax.plot(dims, v2_simd_eff,       '^-',  color='tab:red',    label='Parallel + SIMD')
ax.plot(dims, v2_collapse_eff,   'D--', color='tab:purple', label='Parallel + collapse(2) + atomic')
ax.axhline(y=1, color='gray', linestyle=':', label='Ideal Efficiency (1.0)')
ax.set_xlabel('Dimension')
ax.set_ylabel('Efficiency')
ax.set_title('Efficiency — Version 2: Parallel Line Matrix Multiplication')
ax.legend(fontsize=9)
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph_part2_efficiency_v2_line.png')
plt.close()
print("Saved graph_part2_efficiency_v2_line.png")

print("\nAll part 2 graphs were successfully created!")

# ─── PART 2.2 ────────────────────────────────────────────────────────────────
import numpy as np

threads    = [4,    8,    12,   16,   20,   24  ]
threads_no24 = [4, 8,    12,   16,   20        ]

# ── Op3: omp parallel for on i ───────────────────────────────────────────────
# Runs 1-5 for 4-20 threads; 24 threads only Runs 1 e 2
op3_gflops_4_20 = [
    np.mean([11.881,  11.617506, 11.9555, 12.0279, 11.9841]),  # 4
    np.mean([14.6352, 14.486212, 14.5829, 14.835,  14.4625]),  # 8
    np.mean([18.3262, 18.503025, 17.9166, 18.28,   18.3335]),  # 12
    np.mean([23.8624, 22.516012, 22.3899, 22.3827, 22.5701]),  # 16
    np.mean([20.6287, 20.620862, 20.0122, 20.3065, 20.1943]),  # 20
]
op3_gflops_24 = np.mean([19.3487, 19.202831])

op3_speedup_4_20 = [
    np.mean([3.585831, 3.521032, 3.561882, 3.597773, 3.575102]),
    np.mean([4.417079, 4.390479, 4.344659, 4.437418, 4.314462]),
    np.mean([5.531063, 5.607894, 5.337879, 5.467893, 5.469272]),
    np.mean([7.201951, 6.824150, 6.670576, 6.695105, 6.733128]),
    np.mean([6.225985, 6.249768, 5.962215, 6.074074, 6.024380]),
]
op3_speedup_24 = np.mean([5.839648, 5.819991])

op3_gflops  = op3_gflops_4_20  + [op3_gflops_24 ]
op3_speedup = op3_speedup_4_20 + [op3_speedup_24]

# ── Op5: omp parallel for + collapse(2) + atomic ─────────────────────────────
# Runs 1-5 for 4-20 threads; 24 threads only Runs 1 e 2
op5_gflops_4_20 = [
    np.mean([1.57631,  1.576585, 1.57674, 1.57666, 1.57659]),
    np.mean([2.36317,  2.362739, 2.36317, 2.36368, 2.36399]),
    np.mean([2.99229,  3.028804, 3.02972, 3.02903, 3.02671]),
    np.mean([3.08541,  3.084304, 3.08538, 3.08458, 3.08322]),
    np.mean([3.07985,  3.079219, 3.04299, 3.06843, 3.06736]),
]
op5_gflops_24 = np.mean([3.05689, 3.076986])

op5_speedup_4_20 = [
    np.mean([3.998070, 4.005142, 3.997780, 4.001486, 3.995876]),
    np.mean([5.993832, 6.002280, 5.991747, 5.998882, 5.991542]),
    np.mean([7.589509, 7.694346, 7.681782, 7.687497, 7.671209]),
    np.mean([7.825698, 7.835337, 7.822910, 7.828500, 7.814431]),
    np.mean([7.811603, 7.822420, 7.715415, 7.787514, 7.774253]),
]
op5_speedup_24 = np.mean([7.753333, 7.816749])

op5_gflops  = op5_gflops_4_20  + [op5_gflops_24 ]
op5_speedup = op5_speedup_4_20 + [op5_speedup_24]

# ── Op4: omp parallel for + simd ─────────────────────────────────────────────
# 4-12 threads: Runs 1-5; 16-20 threads: Runs 1-5; 24 threads: Runs 1-2
# Note: times for 16+ threads are anomalous (it scales very poorly).
op4_gflops_4_12 = [
    np.mean([4.78821,  4.716047, 4.78859, 4.7728,  4.81572]),  # 4
    np.mean([3.61756,  3.609604, 3.60268, 3.61343, 3.60294]),  # 8
    np.mean([2.66699,  2.708528, 2.6638,  2.64222, 2.65868]),  # 12
]
op4_gflops_16_20 = [
    np.mean([0.316676, 0.297023, 0.298953, 0.301967, 0.295964]),  # 16
    np.mean([0.205468, 0.248436, 0.194069, 0.190435, 0.216088]),  # 20
]
op4_gflops_24 = np.mean([0.148965, 0.151059])

op4_speedup_4_12 = [
    np.mean([1.070348, 1.108343, 1.072383, 1.060121, 1.072837]),
    np.mean([0.808662, 0.848312, 0.806807, 0.802603, 0.802655]),
    np.mean([0.596174, 0.636545, 0.596548, 0.586881, 0.592295]),
]
op4_speedup_16_20 = [
    np.mean([0.070789, 0.069805, 0.066949, 0.067072, 0.065934]),
    np.mean([0.045930, 0.058386, 0.043461, 0.042299, 0.048140]),
]
op4_speedup_24 = np.mean([0.033299, 0.035501])

op4_gflops  = op4_gflops_4_12  + op4_gflops_16_20  + [op4_gflops_24 ]
op4_speedup = op4_speedup_4_12 + op4_speedup_16_20 + [op4_speedup_24]

# ─── GRAPH 9: GFLOPS - Part 2.2 ──────────────────────────────────────────
fig, ax = plt.subplots(figsize=(9, 5))
ax.plot(threads,     op3_gflops,  'o-',  color='tab:blue',   label='omp parallel for on i')
ax.plot(threads,     op5_gflops,  's--', color='tab:green',  label='collapse(2) + atomic')
ax.plot(threads,     op4_gflops,  '^-',  color='tab:red',    label='omp parallel for + simd')
ax.annotate('* 24 threads: avg of 2 runs only',
            xy=(0.01, 0.01), xycoords='axes fraction', fontsize=8, color='gray')
ax.set_xlabel('Number of Threads')
ax.set_ylabel('GFLOPS')
ax.set_title('GFLOPS vs Thread Count — Version 2 (size=8192×8192)')
ax.legend(fontsize=9)
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph_part2_gflops_scalability.png')
plt.close()
print("Saved graph_part2_gflops_scalability.png")

# ─── GRAPH 10: Speedup - Part 2.2 ─────────────────────────────────────────
fig, ax = plt.subplots(figsize=(9, 5))
ax.plot(threads, op3_speedup,  'o-',  color='tab:blue',   label='omp parallel for on i')
ax.plot(threads, op5_speedup,  's--', color='tab:green',  label='collapse(2) + atomic')
ax.plot(threads, op4_speedup,  '^-',  color='tab:red',    label='omp parallel for + simd')
ax.plot(threads, threads,      'k:',  label='Ideal Speedup')
ax.annotate('* 24 threads: avg of 2 runs only',
            xy=(0.01, 0.01), xycoords='axes fraction', fontsize=8, color='gray')
ax.set_xlabel('Number of Threads')
ax.set_ylabel('Speedup')
ax.set_title('Speedup vs Thread Count — Version 2 (size=8192×8192)')
ax.legend(fontsize=9)
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph_part2_speedup_scalability.png')
plt.close()
print("Saved graph_part2_speedup_scalability.png")

print("\nPart 2.2 graphs successfully generated!")