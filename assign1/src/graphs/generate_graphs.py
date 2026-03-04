import matplotlib.pyplot as plt
import numpy as np

# Raw data (média dos 3 runs) 

# C++ OnMult
cpp_mult_dims  = [1024, 1536, 2048, 2560, 3072]
cpp_mult_times = [
    np.mean([3.154, 3.132, 3.166]),
    np.mean([14.705, 13.832, 11.460]),
    np.mean([41.566, 35.357, 30.497]),
    np.mean([79.826, 78.141, 79.631]),
    np.mean([167.728, 182.360, 149.838]),
]
cpp_mult_gflops = [(2*n**3)/t/1e9 for n,t in zip(cpp_mult_dims, cpp_mult_times)]

# Java OnMult
java_mult_dims  = [1024, 1536, 2048, 2560, 3072]
java_mult_times = [
    np.mean([3.104, 3.145, 3.138]),
    np.mean([17.074, 12.811, 12.314]),
    np.mean([34.234, 30.948, 33.935]),
    np.mean([97.660, 86.523, 85.217]),
    np.mean([148.179, 146.113, 133.256]),
]
java_mult_gflops = [(2*n**3)/t/1e9 for n,t in zip(java_mult_dims, java_mult_times)]

# C++ OnMultLine
cpp_line_dims  = [1024, 1536, 2048, 2560, 3072, 4096, 6144, 8192, 10240]
cpp_line_times = [
    np.mean([0.438, 0.424, 0.441]),
    np.mean([1.589, 1.566, 1.591]),
    np.mean([4.511, 4.472, 4.440]),
    np.mean([9.037, 9.066, 9.024]),
    np.mean([16.060, 15.899, 15.836]),
    np.mean([41.767, 40.770, 40.317]),
    np.mean([140.740, 138.557, 138.390]),
    np.mean([327.217, 325.855, 326.972]),
    np.mean([640.067, 634.799, 634.141]),
]
cpp_line_gflops = [(2*n**3)/t/1e9 for n,t in zip(cpp_line_dims, cpp_line_times)]

# Java OnMultLine
java_line_dims  = [1024, 1536, 2048, 2560, 3072]
java_line_times = [
    np.mean([0.481, 0.505, 0.501]),
    np.mean([1.675, 1.686, 1.694]),
    np.mean([4.770, 4.536, 4.636]),
    np.mean([8.876, 9.016, 8.962]),
    np.mean([15.810, 15.763, 15.753]),
]
java_line_gflops = [(2*n**3)/t/1e9 for n,t in zip(java_line_dims, java_line_times)]

# C++ OnMultBlock
block_dims = [4096, 6144, 8192, 10240]

block128_times = [
    np.mean([31.034, 31.613, 30.822]),
    np.mean([110.798, 110.891, 104.426]),
    np.mean([269.559, 269.623, 251.518]),
    np.mean([528.258, 528.253, 504.204]),
]
block256_times = [
    np.mean([29.598, 29.651, 28.965]),
    np.mean([101.721, 103.367, 99.679]),
    np.mean([250.140, 242.982, 239.094]),
    np.mean([479.403, 477.229, 470.876]),
]
block512_times = [
    np.mean([29.304, 28.883, 28.911]),
    np.mean([99.279, 97.822, 97.788]),
    np.mean([269.307, 231.575, 231.297]),
    np.mean([461.228, 451.575, 451.498]),
]
block128_gflops = [(2*n**3)/t/1e9 for n,t in zip(block_dims, block128_times)]
block256_gflops = [(2*n**3)/t/1e9 for n,t in zip(block_dims, block256_times)]
block512_gflops = [(2*n**3)/t/1e9 for n,t in zip(block_dims, block512_times)]

# Cache Misses

cpp_mult_l1 = [
    np.mean([955753819,   950118886,   974971956]),
    np.mean([3262215693,  3249154549,  3278150233]),
    np.mean([7826805783,  7868643398,  7922973602]),
    np.mean([16529276100, 16469026201, 16599912162]),
    np.mean([28643994483, 28642882853, 28703457044]),
]
cpp_mult_l2 = [
    np.mean([954209977,   946118331,   973939329]),
    np.mean([3230086633,  3227171878,  3273550443]),
    np.mean([7671790023,  7714297071,  7797925907]),
    np.mean([15716996017, 15688626444, 15753485021]),
    np.mean([27191396997, 27173076523, 27297168019]),
]
cpp_line_l1 = [
    np.mean([51963739,   52998303,   42722846]),
    np.mean([194342382,  193346245,  189264844]),
    np.mean([535926528,  531239582,  527592543]),
    np.mean([1126326656, 1117408110, 1188327005]),
    np.mean([2268646816, 2251509396, 2268957293]),
]
cpp_line_l2 = [
    np.mean([818336,    2158043,   801331]),
    np.mean([9736455,   8304295,   9464536]),
    np.mean([68736584,  70716770,  69584803]),
    np.mean([161280328, 159078078, 166078153]),
    np.mean([332908480, 324236032, 320468900]),
]

line_l1_large = [
    np.mean([9931031478,   10053066102,  10043338567]),
    np.mean([38654476179,  38865833279,  38707252079]),
    np.mean([92555356623,  92272992072,  92317366086]),
    np.mean([179193213216, 179951706503, 179742886575]),
]
line_l2_large = [
    np.mean([1092618316,  1060962235,  1032708996]),
    np.mean([3648856046,  3565013434,  3589832317]),
    np.mean([8421378737,  8337531084,  8464295701]),
    np.mean([16359647575, 16232032256, 16315778704]),
]
block128_l1 = [
    np.mean([4303423565,  4499661832,  4505061083]),
    np.mean([16158346511, 15900657041, 14362649257]),
    np.mean([39570757869, 39360746980, 35492460567]),
    np.mean([76243197454, 76719636787, 70557691845]),
]
block128_l2 = [
    np.mean([252371398,  584715193,  43475815]),
    np.mean([4853691360, 5058540999, 798741146]),
    np.mean([17233285364,17871912914, 5001377707]),
    np.mean([34976649117,36652819747,19464629505]),
]
block256_l1 = [
    np.mean([5114763012,  5193795616,  5223561811]),
    np.mean([16951578795, 17435233107, 17190401321]),
    np.mean([40783116973, 41883494807, 40682454418]),
    np.mean([80049451403, 80815843368, 78082295699]),
]
block256_l2 = [
    np.mean([559284095,  481718433,  203993790]),
    np.mean([3226345718, 3283684215, 1933121240]),
    np.mean([8474867871, 6044799287, 6562346031]),
    np.mean([17948929374,14217655591,14879401626]),
]
block512_l1 = [
    np.mean([5775438939,  5491979086,  5486786023]),
    np.mean([19058967960, 18158783986, 18457453787]),
    np.mean([42690254426, 44579325569, 44372056108]),
    np.mean([88566037428, 86025432636, 85170967858]),
]
block512_l2 = [
    np.mean([606316780,  568206782,  574581604]),
    np.mean([2005578081, 2000336880, 1948651356]),
    np.mean([5554771648, 4676412250, 4580166253]),
    np.mean([9298569432, 8929749385, 8890510432]),
]

plt.rcParams.update({'font.size': 11, 'figure.dpi': 150})

# Gráfico 1: Tempo de execução - Simple vs Line (C++ e Java)
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(cpp_mult_dims,    cpp_mult_times,                          'o-',  color='tab:red',    label='Simple (C/C++)')
ax.plot(java_mult_dims,   java_mult_times,                         's--', color='tab:orange', label='Simple (Java)')
ax.plot(cpp_line_dims[:5],[cpp_line_times[i] for i in range(5)],  '^-',  color='tab:blue',   label='Line (C/C++)')
ax.plot(java_line_dims,   java_line_times,                         'D--', color='tab:green',  label='Line (Java)')
ax.set_xlabel('Dimension')
ax.set_ylabel('Time (s)')
ax.set_title('Execution time comparison between Simple and Line\nMultiplication Matrices (C/C++ and Java)')
ax.legend()
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph1_execution_time.png')
plt.close()
print("Saved graph1_execution_time.png")

# Gráfico 2: Cache misses - Simple vs Line (C++) 
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(cpp_mult_dims, [v/1e9 for v in cpp_mult_l1], 'o-',  color='tab:red',    label='L1 Cache Misses (Simple)')
ax.plot(cpp_mult_dims, [v/1e9 for v in cpp_mult_l2], 's--', color='tab:orange', label='L2 Cache Misses (Simple)')
ax.plot(cpp_mult_dims, [v/1e9 for v in cpp_line_l1], '^-',  color='tab:blue',   label='L1 Cache Misses (Line)')
ax.plot(cpp_mult_dims, [v/1e9 for v in cpp_line_l2], 'D--', color='tab:green',  label='L2 Cache Misses (Line)')
ax.set_xlabel('Dimension')
ax.set_ylabel('Cache misses (x10⁹)')
ax.set_title('L1 and L2 data cache misses between Simple and Line\nMultiplication Matrices (C/C++)')
ax.legend()
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph2_cache_misses_simple_line.png')
plt.close()
print("Saved graph2_cache_misses_simple_line.png")

# Gráfico 3: L1 cache misses - Line vs Block 
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(block_dims, [v/1e9 for v in line_l1_large],  'o-',  color='tab:blue',   label='L1 Cache Miss (Line)')
ax.plot(block_dims, [v/1e9 for v in block128_l1],    's--', color='tab:orange', label='L1 Cache Miss (128)')
ax.plot(block_dims, [v/1e9 for v in block256_l1],    '^-',  color='tab:green',  label='L1 Cache Miss (256)')
ax.plot(block_dims, [v/1e9 for v in block512_l1],    'D--', color='tab:red',    label='L1 Cache Miss (512)')
ax.set_xlabel('Dimension')
ax.set_ylabel('Cache misses (x10⁹)')
ax.set_title('L1 data cache misses between Line and Block\nMultiplication Matrices (C/C++)')
ax.legend()
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph3_l1_misses_line_block.png')
plt.close()
print("Saved graph3_l1_misses_line_block.png")

# Gráfico 4: L2 cache misses - Line vs Block 
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(block_dims, [v/1e9 for v in line_l2_large],  'o-',  color='tab:blue',   label='L2 Cache Miss (Line)')
ax.plot(block_dims, [v/1e9 for v in block128_l2],    's--', color='tab:orange', label='L2 Cache Miss (128)')
ax.plot(block_dims, [v/1e9 for v in block256_l2],    '^-',  color='tab:green',  label='L2 Cache Miss (256)')
ax.plot(block_dims, [v/1e9 for v in block512_l2],    'D--', color='tab:red',    label='L2 Cache Miss (512)')
ax.set_xlabel('Dimension')
ax.set_ylabel('Cache misses (x10⁹)')
ax.set_title('L2 data cache misses between Line and Block\nMultiplication Matrices (C/C++)')
ax.legend()
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph4_l2_misses_line_block.png')
plt.close()
print("Saved graph4_l2_misses_line_block.png")

# Gráfico 5: GFLOPS - Simple vs Line (C++) 
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(cpp_mult_dims, cpp_mult_gflops, 's-', color='tab:red',   label='Simple (C/C++)')
ax.plot(cpp_line_dims, cpp_line_gflops, 'o-', color='tab:green', label='Line (C/C++)')
ax.set_xlabel('Dimension')
ax.set_ylabel('GFLOPS')
ax.set_title('GFLOPS comparison between Simple and Line\nMultiplication Matrices (C/C++)')
ax.legend()
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph5_gflops_simple_line_cpp.png')
plt.close()
print("Saved graph5_gflops_simple_line_cpp.png")

# Gráfico 6: GFLOPS - Simple vs Line (Java) 
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(java_mult_dims, java_mult_gflops, 's-', color='tab:orange', label='Simple (Java)')
ax.plot(java_line_dims, java_line_gflops, 'o-', color='tab:blue',   label='Line (Java)')
ax.set_xlabel('Dimension')
ax.set_ylabel('GFLOPS')
ax.set_title('GFLOPS comparison between Simple and Line\nMultiplication Matrices (Java)')
ax.legend()
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph6_gflops_simple_line_java.png')
plt.close()
print("Saved graph6_gflops_simple_line_java.png")

# Gráfico 7: GFLOPS - Line vs Block (C++) 
line_gflops_large = [(2*n**3)/t/1e9 for n,t in zip(block_dims, [
    np.mean([41.767, 40.770, 40.317]),
    np.mean([140.740, 138.557, 138.390]),
    np.mean([327.217, 325.855, 326.972]),
    np.mean([640.067, 634.799, 634.141]),
])]
fig, ax = plt.subplots(figsize=(8, 5))
ax.plot(block_dims, line_gflops_large, 'o-',  color='tab:blue',   label='Line (C/C++)')
ax.plot(block_dims, block128_gflops,   's--', color='tab:orange', label='Block (128)')
ax.plot(block_dims, block256_gflops,   '^-',  color='tab:green',  label='Block (256)')
ax.plot(block_dims, block512_gflops,   'D--', color='tab:red',    label='Block (512)')
ax.set_xlabel('Dimension')
ax.set_ylabel('GFLOPS')
ax.set_title('GFLOPS comparison between Line and Block\nMultiplication Matrices (C/C++)')
ax.legend()
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph7_gflops_line_block.png')
plt.close()
print("Saved graph7_gflops_line_block.png")

# Gráfico 8: GFLOPS - Visão geral de todos 
fig, ax = plt.subplots(figsize=(9, 5))
ax.plot(cpp_mult_dims,  cpp_mult_gflops,    'o-',  color='tab:red',    label='Simple C++')
ax.plot(java_mult_dims, java_mult_gflops,   's--', color='tab:orange', label='Simple Java')
ax.plot(cpp_line_dims,  cpp_line_gflops,    '^-',  color='tab:blue',   label='Line C++')
ax.plot(java_line_dims, java_line_gflops,   'D--', color='tab:cyan',   label='Line Java')
ax.plot(block_dims,     block128_gflops,    'P-',  color='tab:green',  label='Block C++ (128)')
ax.plot(block_dims,     block256_gflops,    'h--', color='tab:purple', label='Block C++ (256)')
ax.plot(block_dims,     block512_gflops,    '*-',  color='tab:brown',  label='Block C++ (512)')
ax.set_xlabel('Dimension')
ax.set_ylabel('GFLOPS')
ax.set_title('GFLOPS — All Algorithms Overview')
ax.legend(fontsize=9)
ax.grid(True, linestyle='--', alpha=0.5)
plt.tight_layout()
plt.savefig('graph8_gflops_all.png')
plt.close()
print("Saved graph8_gflops_all.png")

print("\nTodos os gráficos gerados com sucesso!")