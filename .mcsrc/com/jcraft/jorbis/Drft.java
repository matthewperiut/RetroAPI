package com.jcraft.jorbis;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class Drft {
	int n;
	float[] trigcache;
	int[] splitcache;
	static int[] ntryh = new int[]{4, 2, 3, 5};
	static float tpi = (float) (Math.PI * 2);
	static float hsqt2 = 0.70710677F;
	static float taui = 0.8660254F;
	static float taur = -0.5F;
	static float sqrt2 = 1.4142135F;

	void backward(float[] fs) {
		if (this.n != 1) {
			drftb1(this.n, fs, this.trigcache, this.trigcache, this.n, this.splitcache);
		}
	}

	void init(int i) {
		this.n = i;
		this.trigcache = new float[3 * i];
		this.splitcache = new int[32];
		fdrffti(i, this.trigcache, this.splitcache);
	}

	void clear() {
		if (this.trigcache != null) {
			this.trigcache = null;
		}

		if (this.splitcache != null) {
			this.splitcache = null;
		}
	}

	static void drfti1(int i, float[] fs, int j, int[] is) {
		int i9 = 0;
		int l = -1;
		int d = i;
		int e = 0;
		int f32 = 101;

		while (true) {
			switch (f32) {
				case 101:
					if (++l < 4) {
						i9 = ntryh[l];
					} else {
						i9 += 2;
					}
				case 104:
					int x = d / i9;
					int y = d - i9 * x;
					if (y != 0) {
						f32 = 101;
						break;
					} else {
						is[++e + 1] = i9;
						d = x;
						if (i9 != 2) {
							f32 = 107;
							break;
						} else if (e == 1) {
							f32 = 107;
							break;
						} else {
							for (int j10 = 1; j10 < e; j10++) {
								int r = e - j10 + 1;
								is[r + 1] = is[r];
							}

							is[2] = 2;
						}
					}
				case 107:
					if (d == 1) {
						is[0] = i;
						is[1] = e;
						float g = tpi / i;
						int v = 0;
						int b = e - 1;
						int o = 1;
						if (b == 0) {
							return;
						}

						for (int m = 0; m < b; m++) {
							int u = is[m + 2];
							int s = 0;
							int q = o * u;
							int z = i / q;
							int a = u - 1;

							for (int var29 = 0; var29 < a; var29++) {
								s += o;
								int k = v;
								float i7 = s * g;
								float j8 = 0.0F;

								for (int t = 2; t < z; t += 2) {
									float f4 = ++j8 * i7;
									fs[j + k++] = (float)Math.cos(f4);
									fs[j + k++] = (float)Math.sin(f4);
								}

								v += z;
							}

							o = q;
						}

						return;
					}

					f32 = 104;
			}
		}
	}

	static void fdrffti(int i, float[] fs, int[] is) {
		if (i != 1) {
			drfti1(i, fs, i, is);
		}
	}

	static void dradf2(int i, int j, float[] fs, float[] gs, float[] hs, int k) {
		int l = 0;
		int m;
		int k10 = m = j * i;
		int n = i << 1;

		for (int j7 = 0; j7 < j; j7++) {
			gs[l << 1] = fs[l] + fs[m];
			gs[(l << 1) + n - 1] = fs[l] - fs[m];
			l += i;
			m += i;
		}

		if (i >= 2) {
			if (i != 2) {
				l = 0;
				m = k10;

				for (int var17 = 0; var17 < j; var17++) {
					n = m;
					int o = (l << 1) + (i << 1);
					int p = l;
					int q = l + l;

					for (int i6 = 2; i6 < i; i6 += 2) {
						n += 2;
						o -= 2;
						p += 2;
						q += 2;
						float g = hs[k + i6 - 2] * fs[n - 1] + hs[k + i6 - 1] * fs[n];
						float f = hs[k + i6 - 2] * fs[n] - hs[k + i6 - 1] * fs[n - 1];
						gs[q] = fs[p] + f;
						gs[o] = f - fs[p];
						gs[q - 1] = fs[p - 1] + g;
						gs[o - 1] = fs[p - 1] - g;
					}

					l += i;
					m += i;
				}

				if (i % 2 == 1) {
					return;
				}
			}

			l = i;
			n = m = i - 1;
			m += k10;

			for (int var18 = 0; var18 < j; var18++) {
				gs[l] = -fs[m];
				gs[l - 1] = fs[n];
				l += i << 1;
				m += i;
				n += i;
			}
		}
	}

	static void dradf4(int i, int j, float[] fs, float[] gs, float[] hs, int k, float[] is, int l, float[] js, int m) {
		int k12 = j * i;
		int l13 = k12;
		int o16 = l13 << 1;
		int m14 = l13 + (l13 << 1);
		int n15 = 0;

		for (int j11 = 0; j11 < j; j11++) {
			float q33 = fs[l13] + fs[m14];
			float t36 = fs[n15] + fs[o16];
			int r19;
			gs[r19 = n15 << 2] = q33 + t36;
			gs[(i << 2) + r19 - 1] = t36 - q33;
			int var46;
			gs[(var46 = r19 + (i << 1)) - 1] = fs[n15] - fs[o16];
			gs[var46] = fs[m14] - fs[l13];
			l13 += i;
			m14 += i;
			n15 += i;
			o16 += i;
		}

		if (i >= 2) {
			if (i != 2) {
				l13 = 0;

				for (int var33 = 0; var33 < j; var33++) {
					m14 = l13;
					o16 = l13 << 2;
					int t21;
					int q18 = (t21 = i << 1) + o16;

					for (int i10 = 2; i10 < i; i10 += 2) {
						m14 += 2;
						n15 = m14;
						o16 += 2;
						q18 -= 2;
						n15 += k12;
						float i25 = hs[k + i10 - 2] * fs[n15 - 1] + hs[k + i10 - 1] * fs[n15];
						float f = hs[k + i10 - 2] * fs[n15] - hs[k + i10 - 1] * fs[n15 - 1];
						n15 += k12;
						float j26 = is[l + i10 - 2] * fs[n15 - 1] + is[l + i10 - 1] * fs[n15];
						float g = is[l + i10 - 2] * fs[n15] - is[l + i10 - 1] * fs[n15 - 1];
						n15 += k12;
						float k27 = js[m + i10 - 2] * fs[n15 - 1] + js[m + i10 - 1] * fs[n15];
						float h = js[m + i10 - 2] * fs[n15] - js[m + i10 - 1] * fs[n15 - 1];
						float r34 = i25 + k27;
						float w = k27 - i25;
						float l28 = f + h;
						float p32 = f - h;
						float n30 = fs[m14] + g;
						float o31 = fs[m14] - g;
						float u = fs[m14 - 1] + j26;
						float v = fs[m14 - 1] - j26;
						gs[o16 - 1] = r34 + u;
						gs[o16] = l28 + n30;
						gs[q18 - 1] = v - p32;
						gs[q18] = w - o31;
						gs[o16 + t21 - 1] = p32 + v;
						gs[o16 + t21] = w + o31;
						gs[q18 + t21 - 1] = u - r34;
						gs[q18 + t21] = l28 - n30;
					}

					l13 += i;
				}

				if ((i & 1) != 0) {
					return;
				}
			}

			m14 = (l13 = k12 + i - 1) + (k12 << 1);
			n15 = i << 2;
			o16 = i;
			int r19 = i << 1;
			int t21 = i;

			for (int var34 = 0; var34 < j; var34++) {
				float m29 = -hsqt2 * (fs[l13] + fs[m14]);
				float s35 = hsqt2 * (fs[l13] - fs[m14]);
				gs[o16 - 1] = s35 + fs[t21 - 1];
				gs[o16 + r19 - 1] = fs[t21 - 1] - s35;
				gs[o16] = m29 - fs[l13 + k12];
				gs[o16 + r19] = m29 + fs[l13 + k12];
				l13 += i;
				m14 += i;
				o16 += n15;
				t21 += i;
			}
		}
	}

	static void dradfg(int i, int j, int k, int l, float[] fs, float[] gs, float[] hs, float[] is, float[] js, float[] ks, int m) {
		int iv = 0;
		float l99 = 0.0F;
		float n101 = 0.0F;
		float m100 = tpi / j;
		l99 = (float)Math.cos(m100);
		n101 = (float)Math.sin(m100);
		int k13 = j + 1 >> 1;
		int kn = j;
		int km = i;
		int kl = i - 1 >> 1;
		int io = k * i;
		int kk = j * i;
		int ko = 100;

		while (true) {
			switch (ko) {
				case 101:
					if (i == 1) {
						ko = 119;
						break;
					} else {
						for (int il = 0; il < l; il++) {
							js[il] = hs[il];
						}

						int ip = 0;

						for (int t = 1; t < j; t++) {
							ip += io;
							iv = ip;

							for (int y = 0; y < k; y++) {
								is[iv] = gs[iv];
								iv += i;
							}
						}

						int in = -i;
						ip = 0;
						if (kl > k) {
							for (int var58 = 1; var58 < j; var58++) {
								ip += io;
								in += i;
								iv = -i + ip;

								for (int z = 0; z < k; z++) {
									int i11 = in - 1;
									iv += i;
									int iw = iv;

									for (int l14 = 2; l14 < i; l14 += 2) {
										i11 += 2;
										iw += 2;
										is[iw - 1] = ks[m + i11 - 1] * gs[iw - 1] + ks[m + i11] * gs[iw];
										is[iw] = ks[m + i11 - 1] * gs[iw] - ks[m + i11] * gs[iw - 1];
									}
								}
							}
						} else {
							for (int var57 = 1; var57 < j; var57++) {
								in += i;
								int j12 = in - 1;
								ip += io;
								iv = ip;

								for (int m15 = 2; m15 < i; m15 += 2) {
									j12 += 2;
									iv += 2;
									int ix = iv;

									for (int a = 0; a < k; a++) {
										is[ix - 1] = ks[m + j12 - 1] * gs[ix - 1] + ks[m + j12] * gs[ix];
										is[ix] = ks[m + j12 - 1] * gs[ix] - ks[m + j12] * gs[ix - 1];
										ix += i;
									}
								}
							}
						}

						ip = 0;
						iv = kn * io;
						if (kl < k) {
							for (int var59 = 1; var59 < k13; var59++) {
								ip += io;
								iv -= io;
								int iy = ip;
								int if = iv;

								for (int n16 = 2; n16 < i; n16 += 2) {
									iy += 2;
									if += 2;
									int jn = iy - i;
									int ju = if - i;

									for (int b = 0; b < k; b++) {
										jn += i;
										ju += i;
										gs[jn - 1] = is[jn - 1] + is[ju - 1];
										gs[ju - 1] = is[jn] - is[ju];
										gs[jn] = is[jn] + is[ju];
										gs[ju] = is[ju - 1] - is[jn - 1];
									}
								}
							}
						} else {
							for (int var60 = 1; var60 < k13; var60++) {
								ip += io;
								iv -= io;
								int iz = ip;
								int ig = iv;

								for (int c = 0; c < k; c++) {
									int jo = iz;
									int jv = ig;

									for (int o17 = 2; o17 < i; o17 += 2) {
										jo += 2;
										jv += 2;
										gs[jo - 1] = is[jo - 1] + is[jv - 1];
										gs[jv - 1] = is[jo] - is[jv];
										gs[jo] = is[jo] + is[jv];
										gs[jv] = is[jv - 1] - is[jo - 1];
									}

									iz += i;
									ig += i;
								}
							}
						}
					}
				case 119:
					for (int im = 0; im < l; im++) {
						hs[im] = js[im];
					}

					int iq = 0;
					iv = kn * l;

					for (int u = 1; u < k13; u++) {
						iq += io;
						iv -= io;
						int ia = iq - i;
						int ih = iv - i;

						for (int d = 0; d < k; d++) {
							ia += i;
							ih += i;
							gs[ia] = is[ia] + is[ih];
							gs[ih] = is[ih] - is[ia];
						}
					}

					float i95 = 1.0F;
					float g93 = 0.0F;
					iq = 0;
					iv = kn * l;
					int ib = (j - 1) * l;

					for (int ij = 1; ij < k13; ij++) {
						iq += l;
						iv -= l;
						float o102 = l99 * i95 - n101 * g93;
						g93 = l99 * g93 + n101 * i95;
						i95 = o102;
						int ji = iq;
						int jp = iv;
						int jw = ib;
						int ja = l;

						for (int var75 = 0; var75 < l; var75++) {
							js[ji++] = hs[var75] + i95 * hs[ja++];
							js[jp++] = g93 * hs[jw++];
						}

						float f92 = i95;
						float k97 = g93;
						float j96 = i95;
						float h94 = g93;
						ji = l;
						jp = (kn - 1) * l;

						for (int var62 = 2; var62 < k13; var62++) {
							ji += l;
							jp -= l;
							float p103 = f92 * j96 - k97 * h94;
							h94 = f92 * h94 + k97 * j96;
							j96 = p103;
							jw = iq;
							ja = iv;
							int je = ji;
							int jh = jp;

							for (int var76 = 0; var76 < l; var76++) {
								js[jw++] += j96 * hs[je++];
								js[ja++] += h94 * hs[jh++];
							}
						}
					}

					iq = 0;

					for (int var63 = 1; var63 < k13; var63++) {
						iq += l;
						iv = iq;

						for (int var77 = 0; var77 < l; var77++) {
							js[var77] += hs[iv++];
						}
					}

					if (i < k) {
						ko = 132;
						break;
					}

					iq = 0;
					iv = 0;

					for (int e = 0; e < k; e++) {
						ib = iq;
						int jj = iv;

						for (int p18 = 0; p18 < i; p18++) {
							fs[jj++] = is[ib++];
						}

						iq += i;
						iv += kk;
					}

					ko = 135;
					break;
				case 132:
					for (int q = 0; q < i; q++) {
						int ir = q;
						iv = q;

						for (int f34 = 0; f34 < k; f34++) {
							fs[iv] = is[ir];
							ir += i;
							iv += kk;
						}
					}
				case 135:
					int is47 = 0;
					iv = i << 1;
					int ic = 0;
					int jk = kn * io;

					for (int v = 1; v < k13; v++) {
						is47 += iv;
						ic += io;
						jk -= io;
						int jq = is47;
						int jx = ic;
						int jb = jk;

						for (int g35 = 0; g35 < k; g35++) {
							fs[jq - 1] = is[jx];
							fs[jq] = is[jb];
							jq += kk;
							jx += i;
							jb += i;
						}
					}

					if (i == 1) {
						return;
					}

					if (kl >= k) {
						is47 = -i;
						ic = 0;
						jk = 0;
						int jr = kn * io;

						for (int var55 = 1; var55 < k13; var55++) {
							is47 += iv;
							ic += iv;
							jk += io;
							jr -= io;
							int jy = is47;
							int jc = ic;
							int jf = jk;
							int ki = jr;

							for (int h36 = 0; h36 < k; h36++) {
								for (int r = 2; r < i; r += 2) {
									int ik = km - r;
									fs[r + jc - 1] = is[r + jf - 1] + is[r + ki - 1];
									fs[ik + jy - 1] = is[r + jf - 1] - is[r + ki - 1];
									fs[r + jc] = is[r + jf] + is[r + ki];
									fs[ik + jy] = is[r + ki] - is[r + jf];
								}

								jy += kk;
								jc += kk;
								jf += i;
								ki += i;
							}
						}

						return;
					}

					ko = 141;
					break;
				case 141:
					int it = -i;
					int id = 0;
					int jl = 0;
					int js73 = kn * io;

					for (int w = 1; w < k13; w++) {
						it += iv;
						id += iv;
						jl += io;
						js73 -= io;

						for (int s = 2; s < i; s += 2) {
							int jz = km + it - s;
							int jd = s + id;
							int jg = s + jl;
							int kj = s + js73;

							for (int ii = 0; ii < k; ii++) {
								fs[jd - 1] = is[jg - 1] + is[kj - 1];
								fs[jz - 1] = is[jg - 1] - is[kj - 1];
								fs[jd] = is[jg] + is[kj];
								fs[jz] = is[kj] - is[jg];
								jz += kk;
								jd += kk;
								jg += i;
								kj += i;
							}
						}
					}

					return;
			}
		}
	}

	static void drftf1(int i, float[] fs, float[] gs, float[] hs, int[] is) {
		int o = is[1];
		int m = 1;
		int l = i;
		int q = i;

		for (int j = 0; j < o; j++) {
			int n = o - j;
			int p = is[n + 1];
			int k = l / p;
			int r = i / l;
			int s = r * k;
			q -= (p - 1) * r;
			m = 1 - m;
			int v = 100;

			label59:
			while (true) {
				switch (v) {
					case 100:
						if (p != 4) {
							v = 102;
						} else {
							int t = q + r;
							int u = t + r;
							if (m != 0) {
								dradf4(r, k, gs, fs, hs, q - 1, hs, t - 1, hs, u - 1);
							} else {
								dradf4(r, k, fs, gs, hs, q - 1, hs, t - 1, hs, u - 1);
							}

							v = 110;
						}
					case 101:
					case 105:
					case 106:
					case 107:
					case 108:
					default:
						break;
					case 102:
						if (p != 2) {
							v = 104;
						} else if (m != 0) {
							v = 103;
						} else {
							dradf2(r, k, fs, gs, hs, q - 1);
							v = 110;
						}
						break;
					case 103:
						dradf2(r, k, gs, fs, hs, q - 1);
					case 104:
						if (r == 1) {
							m = 1 - m;
						}

						if (m != 0) {
							v = 109;
						} else {
							dradfg(r, p, k, s, fs, fs, fs, gs, gs, hs, q - 1);
							m = 1;
							v = 110;
						}
						break;
					case 109:
						dradfg(r, p, k, s, gs, gs, gs, fs, fs, hs, q - 1);
						m = 0;
					case 110:
						break label59;
				}
			}

			l = k;
		}

		if (m != 1) {
			for (int i5 = 0; i5 < i; i5++) {
				fs[i5] = gs[i5];
			}
		}
	}

	static void dradb2(int i, int j, float[] fs, float[] gs, float[] hs, int k) {
		int k8 = j * i;
		int l = 0;
		int m = 0;
		int n = (i << 1) - 1;

		for (int j7 = 0; j7 < j; j7++) {
			gs[l] = fs[m] + fs[n + m];
			gs[l + k8] = fs[m] - fs[n + m];
			m = (l += i) << 1;
		}

		if (i >= 2) {
			if (i != 2) {
				l = 0;
				m = 0;

				for (int var17 = 0; var17 < j; var17++) {
					n = l;
					int o = m;
					int p = m + (i << 1);
					int q = k8 + l;

					for (int i6 = 2; i6 < i; i6 += 2) {
						n += 2;
						o += 2;
						p -= 2;
						q += 2;
						gs[n - 1] = fs[o - 1] + fs[p - 1];
						float g = fs[o - 1] - fs[p - 1];
						gs[n] = fs[o] - fs[p];
						float f = fs[o] + fs[p];
						gs[q - 1] = hs[k + i6 - 2] * g - hs[k + i6 - 1] * f;
						gs[q] = hs[k + i6 - 2] * f + hs[k + i6 - 1] * g;
					}

					m = (l += i) << 1;
				}

				if (i % 2 == 1) {
					return;
				}
			}

			l = i - 1;
			m = i - 1;

			for (int var18 = 0; var18 < j; var18++) {
				gs[l] = fs[m] + fs[m];
				gs[l + k8] = -(fs[m + 1] + fs[m + 1]);
				l += i;
				m += i << 1;
			}
		}
	}

	static void dradb3(int i, int j, float[] fs, float[] gs, float[] hs, int k, float[] is, int l) {
		int k10 = j * i;
		int l11 = 0;
		int m12 = k10 << 1;
		int n13 = i << 1;
		int o14 = i + (i << 1);
		int p15 = 0;

		for (int j9 = 0; j9 < j; j9++) {
			float q32 = fs[n13 - 1] + fs[n13 - 1];
			float k26 = fs[p15] + taur * q32;
			gs[l11] = fs[p15] + q32;
			float g = taui * (fs[n13] + fs[n13]);
			gs[l11 + k10] = k26 - g;
			gs[l11 + m12] = k26 + g;
			l11 += i;
			n13 += o14;
			p15 += o14;
		}

		if (i != 1) {
			l11 = 0;
			n13 = i << 1;

			for (int var31 = 0; var31 < j; var31++) {
				int r17 = l11 + (l11 << 1);
				int q16 = p15 = r17 + n13;
				int s = l11;
				int t;
				int u = (t = l11 + k10) + k10;

				for (int i8 = 2; i8 < i; i8 += 2) {
					p15 += 2;
					q16 -= 2;
					r17 += 2;
					s += 2;
					t += 2;
					u += 2;
					float r33 = fs[p15 - 1] + fs[q16 - 1];
					float l27 = fs[r17 - 1] + taur * r33;
					gs[s - 1] = fs[r17 - 1] + r33;
					float p31 = fs[p15] - fs[q16];
					float f = fs[r17] + taur * p31;
					gs[s] = fs[r17] + p31;
					float m28 = taui * (fs[p15 - 1] - fs[q16 - 1]);
					float h = taui * (fs[p15] + fs[q16]);
					float n29 = l27 - h;
					float o30 = l27 + h;
					float i24 = f + m28;
					float j25 = f - m28;
					gs[t - 1] = hs[k + i8 - 2] * n29 - hs[k + i8 - 1] * i24;
					gs[t] = hs[k + i8 - 2] * i24 + hs[k + i8 - 1] * n29;
					gs[u - 1] = is[l + i8 - 2] * o30 - is[l + i8 - 1] * j25;
					gs[u] = is[l + i8 - 2] * j25 + is[l + i8 - 1] * o30;
				}

				l11 += i;
			}
		}
	}

	static void dradb4(int i, int j, float[] fs, float[] gs, float[] hs, int k, float[] is, int l, float[] js, int m) {
		int k12 = j * i;
		int l13 = 0;
		int m14 = i << 2;
		int n15 = 0;
		int u22 = i << 1;

		for (int j11 = 0; j11 < j; j11++) {
			int o16 = n15 + u22;
			int r19 = l13;
			float x = fs[o16 - 1] + fs[o16 - 1];
			float z = fs[o16] + fs[o16];
			int var43;
			float r37 = fs[n15] - fs[(var43 = o16 + u22) - 1];
			float u40 = fs[n15] + fs[var43 - 1];
			gs[r19] = u40 + x;
			int var46;
			gs[var46 = r19 + k12] = r37 - z;
			gs[r19 = var46 + k12] = u40 - x;
			int var48;
			gs[var48 = r19 + k12] = r37 + z;
			l13 += i;
			n15 += m14;
		}

		if (i >= 2) {
			if (i != 2) {
				l13 = 0;

				for (int var35 = 0; var35 < j; var35++) {
					int var44;
					int s20 = (var44 = n15 = (m14 = l13 << 2) + u22) + u22;
					int v23 = l13;

					for (int i10 = 2; i10 < i; i10 += 2) {
						m14 += 2;
						n15 += 2;
						var44 -= 2;
						s20 -= 2;
						v23 += 2;
						float l31 = fs[m14] + fs[s20];
						float n33 = fs[m14] - fs[s20];
						float p35 = fs[n15] - fs[var44];
						float a = fs[n15] + fs[var44];
						float s38 = fs[m14 - 1] - fs[s20 - 1];
						float v41 = fs[m14 - 1] + fs[s20 - 1];
						float q36 = fs[n15 - 1] - fs[var44 - 1];
						float y = fs[n15 - 1] + fs[var44 - 1];
						gs[v23 - 1] = v41 + y;
						float j29 = v41 - y;
						gs[v23] = n33 + p35;
						float g = n33 - p35;
						float i28 = s38 - a;
						float k30 = s38 + a;
						float f = l31 + q36;
						float h = l31 - q36;
						int w24;
						gs[(w24 = v23 + k12) - 1] = hs[k + i10 - 2] * i28 - hs[k + i10 - 1] * f;
						gs[w24] = hs[k + i10 - 2] * f + hs[k + i10 - 1] * i28;
						int var54;
						gs[(var54 = w24 + k12) - 1] = is[l + i10 - 2] * j29 - is[l + i10 - 1] * g;
						gs[var54] = is[l + i10 - 2] * g + is[l + i10 - 1] * j29;
						gs[(w24 = var54 + k12) - 1] = js[m + i10 - 2] * k30 - js[m + i10 - 1] * h;
						gs[w24] = js[m + i10 - 2] * h + js[m + i10 - 1] * k30;
					}

					l13 += i;
				}

				if (i % 2 == 1) {
					return;
				}
			}

			l13 = i;
			m14 = i << 2;
			n15 = i - 1;
			int q18 = i + (i << 1);

			for (int var36 = 0; var36 < j; var36++) {
				int t21 = n15;
				float m32 = fs[l13] + fs[q18];
				float o34 = fs[q18] - fs[l13];
				float t39 = fs[l13 - 1] - fs[q18 - 1];
				float w42 = fs[l13 - 1] + fs[q18 - 1];
				gs[t21] = w42 + w42;
				int var51;
				gs[var51 = t21 + k12] = sqrt2 * (t39 - m32);
				gs[t21 = var51 + k12] = o34 + o34;
				int var53;
				gs[var53 = t21 + k12] = -sqrt2 * (t39 + m32);
				n15 += i;
				l13 += m14;
				q18 += m14;
			}
		}
	}

	static void dradbg(int i, int j, int k, int l, float[] fs, float[] gs, float[] hs, float[] is, float[] js, float[] ks, int m) {
		int k13 = 0;
		int it = 0;
		int kx = 0;
		int kd = 0;
		float l117 = 0.0F;
		float n119 = 0.0F;
		int ke = 0;
		int kf = 100;

		while (true) {
			switch (kf) {
				case 100:
					kx = j * i;
					it = k * i;
					float m118 = tpi / j;
					l117 = (float)Math.cos(m118);
					n119 = (float)Math.sin(m118);
					kd = i - 1 >>> 1;
					ke = j;
					k13 = j + 1 >>> 1;
					if (i < k) {
						kf = 103;
						break;
					}

					int iu = 0;
					int id = 0;

					for (int b = 0; b < k; b++) {
						int jm = iu;
						int jv = id;

						for (int l14 = 0; l14 < i; l14++) {
							is[jm] = fs[jv];
							jm++;
							jv++;
						}

						iu += i;
						id += kx;
					}

					kf = 106;
					break;
				case 103:
					int iv = 0;

					for (int m15 = 0; m15 < i; m15++) {
						int ie = iv;
						int jn = iv;

						for (int c = 0; c < k; c++) {
							is[ie] = fs[jn];
							ie += i;
							jn += kx;
						}

						iv++;
					}
				case 106:
					int iw = 0;
					int if = ke * it;
					int var124;
					int ko = var124 = i << 1;

					for (int t = 1; t < k13; t++) {
						iw += it;
						if -= it;
						int jo = iw;
						int jw = if;
						int ki = var124;

						for (int d = 0; d < k; d++) {
							is[jo] = fs[ki - 1] + fs[ki - 1];
							is[jw] = fs[ki] + fs[ki];
							jo += i;
							jw += i;
							ki += kx;
						}

						var124 += ko;
					}

					if (i == 1) {
						kf = 116;
					} else {
						if (kd < k) {
							kf = 112;
							break;
						}

						iw = 0;
						if = ke * it;
						ko = 0;

						for (int var63 = 1; var63 < k13; var63++) {
							iw += it;
							if -= it;
							int jp = iw;
							int jx = if;
							ko += i << 1;
							int kr = ko;

							for (int e = 0; e < k; e++) {
								var124 = jp;
								int kj = jx;
								int ku = kr;
								int ky = kr;

								for (int n16 = 2; n16 < i; n16 += 2) {
									var124 += 2;
									kj += 2;
									ku += 2;
									ky -= 2;
									is[var124 - 1] = fs[ku - 1] + fs[ky - 1];
									is[kj - 1] = fs[ku - 1] - fs[ky - 1];
									is[var124] = fs[ku] - fs[ky];
									is[kj] = fs[ku] + fs[ky];
								}

								jp += i;
								jx += i;
								kr += kx;
							}
						}

						kf = 116;
					}
					break;
				case 112:
					int ix = 0;
					int ig = ke * it;
					int kp = 0;

					for (int u = 1; u < k13; u++) {
						ix += it;
						ig -= it;
						int jq = ix;
						int jy = ig;
						kp += i << 1;
						int ks99 = kp;
						int kv = kp;

						for (int o17 = 2; o17 < i; o17 += 2) {
							jq += 2;
							jy += 2;
							ks99 += 2;
							kv -= 2;
							int je = jq;
							int kk = jy;
							int kz = ks99;
							int kb = kv;

							for (int f34 = 0; f34 < k; f34++) {
								is[je - 1] = fs[kz - 1] + fs[kb - 1];
								is[kk - 1] = fs[kz - 1] - fs[kb - 1];
								is[je] = fs[kz] - fs[kb];
								is[kk] = fs[kz] + fs[kb];
								je += i;
								kk += i;
								kz += kx;
								kb += kx;
							}
						}
					}
				case 116:
					float i113 = 1.0F;
					float g111 = 0.0F;
					int iy = 0;
					int var94;
					int kw = var94 = ke * l;
					int jr = (j - 1) * l;

					for (int im = 1; im < k13; im++) {
						iy += l;
						var94 -= l;
						float o120 = l117 * i113 - n119 * g111;
						g111 = l117 * g111 + n119 * i113;
						i113 = o120;
						int jz = iy;
						int jf = var94;
						int kl = 0;
						int kq = l;
						int kt = jr;

						for (int in = 0; in < l; in++) {
							hs[jz++] = js[kl++] + i113 * js[kq++];
							hs[jf++] = g111 * js[kt++];
						}

						float f110 = i113;
						float k115 = g111;
						float j114 = i113;
						float h112 = g111;
						kl = l;
						kq = kw - l;

						for (int v = 2; v < k13; v++) {
							kl += l;
							kq -= l;
							float p121 = f110 * j114 - k115 * h112;
							h112 = f110 * h112 + k115 * j114;
							j114 = p121;
							jz = iy;
							jf = var94;
							int ka = kl;
							int kc = kq;

							for (int var75 = 0; var75 < l; var75++) {
								hs[jz++] += j114 * js[ka++];
								hs[jf++] += h112 * js[kc++];
							}
						}
					}

					iy = 0;

					for (int w = 1; w < k13; w++) {
						iy += l;
						var94 = iy;

						for (int io = 0; io < l; io++) {
							js[io] += js[var94++];
						}
					}

					iy = 0;
					var94 = ke * it;

					for (int var60 = 1; var60 < k13; var60++) {
						iy += it;
						var94 -= it;
						jr = iy;
						int ja = var94;

						for (int g35 = 0; g35 < k; g35++) {
							is[jr] = gs[jr] - gs[ja];
							is[ja] = gs[jr] + gs[ja];
							jr += i;
							ja += i;
						}
					}

					if (i == 1) {
						kf = 132;
					} else {
						if (kd < k) {
							kf = 128;
							break;
						}

						iy = 0;
						var94 = ke * it;

						for (int var61 = 1; var61 < k13; var61++) {
							iy += it;
							var94 -= it;
							jr = iy;
							int jb = var94;

							for (int h36 = 0; h36 < k; h36++) {
								int jg = jr;
								int km = jb;

								for (int p18 = 2; p18 < i; p18 += 2) {
									jg += 2;
									km += 2;
									is[jg - 1] = gs[jg - 1] - gs[km];
									is[km - 1] = gs[jg - 1] + gs[km];
									is[jg] = gs[jg] + gs[km - 1];
									is[km] = gs[jg] - gs[km - 1];
								}

								jr += i;
								jb += i;
							}
						}

						kf = 132;
					}
					break;
				case 128:
					int iz = 0;
					int ji = ke * it;

					for (int x = 1; x < k13; x++) {
						iz += it;
						ji -= it;
						int js73 = iz;
						int jc = ji;

						for (int q = 2; q < i; q += 2) {
							js73 += 2;
							jc += 2;
							int jh = js73;
							int kn = jc;

							for (int ii = 0; ii < k; ii++) {
								is[jh - 1] = gs[jh - 1] - gs[kn];
								is[kn - 1] = gs[jh - 1] + gs[kn];
								is[jh] = gs[jh] + gs[kn - 1];
								is[kn] = gs[jh] - gs[kn - 1];
								jh += i;
								kn += i;
							}
						}
					}
				case 132:
					if (i == 1) {
						return;
					}

					for (int ip = 0; ip < l; ip++) {
						hs[ip] = js[ip];
					}

					int ia = 0;

					for (int y = 1; y < j; y++) {
						int jj = ia += it;

						for (int ij = 0; ij < k; ij++) {
							gs[jj] = is[jj];
							jj += i;
						}
					}

					if (kd <= k) {
						int iq = -i - 1;
						ia = 0;

						for (int var56 = 1; var56 < j; var56++) {
							iq += i;
							ia += it;
							int i11 = iq;
							int jk = ia;

							for (int r = 2; r < i; r += 2) {
								jk += 2;
								i11 += 2;
								int jt = jk;

								for (int ik = 0; ik < k; ik++) {
									gs[jt - 1] = ks[m + i11 - 1] * is[jt - 1] - ks[m + i11] * is[jt];
									gs[jt] = ks[m + i11 - 1] * is[jt] + ks[m + i11] * is[jt - 1];
									jt += i;
								}
							}
						}

						return;
					}

					kf = 139;
					break;
				case 139:
					int ir = -i - 1;
					int ib = 0;

					for (int z = 1; z < j; z++) {
						ir += i;
						ib += it;
						int jl = ib;

						for (int il = 0; il < k; il++) {
							int j12 = ir;
							int ju = jl;

							for (int s = 2; s < i; s += 2) {
								j12 += 2;
								ju += 2;
								gs[ju - 1] = ks[m + j12 - 1] * is[ju - 1] - ks[m + j12] * is[ju];
								gs[ju] = ks[m + j12 - 1] * is[ju] + ks[m + j12] * is[ju - 1];
							}

							jl += i;
						}
					}

					return;
			}
		}
	}

	static void drftb1(int i, float[] fs, float[] gs, float[] hs, int j, int[] is) {
		int l = 0;
		int o = 0;
		int t = 0;
		int u = 0;
		int n = is[1];
		int m = 0;
		int k = 1;
		int p = 1;

		for (int j7 = 0; j7 < n; j7++) {
			int v = 100;

			label68:
			while (true) {
				switch (v) {
					case 100:
						o = is[j7 + 2];
						l = o * k;
						t = i / l;
						u = t * k;
						if (o != 4) {
							v = 103;
						} else {
							int q = p + t;
							int s = q + t;
							if (m != 0) {
								dradb4(t, k, gs, fs, hs, j + p - 1, hs, j + q - 1, hs, j + s - 1);
							} else {
								dradb4(t, k, fs, gs, hs, j + p - 1, hs, j + q - 1, hs, j + s - 1);
							}

							m = 1 - m;
							v = 115;
						}
						break;
					case 103:
						if (o != 2) {
							v = 106;
						} else {
							if (m != 0) {
								dradb2(t, k, gs, fs, hs, j + p - 1);
							} else {
								dradb2(t, k, fs, gs, hs, j + p - 1);
							}

							m = 1 - m;
							v = 115;
						}
						break;
					case 106:
						if (o != 3) {
							v = 109;
						} else {
							int r = p + t;
							if (m != 0) {
								dradb3(t, k, gs, fs, hs, j + p - 1, hs, j + r - 1);
							} else {
								dradb3(t, k, fs, gs, hs, j + p - 1, hs, j + r - 1);
							}

							m = 1 - m;
							v = 115;
						}
						break;
					case 109:
						if (m != 0) {
							dradbg(t, o, k, u, gs, gs, gs, fs, fs, hs, j + p - 1);
						} else {
							dradbg(t, o, k, u, fs, fs, fs, gs, gs, hs, j + p - 1);
						}

						if (t == 1) {
							m = 1 - m;
						}
					case 115:
						break label68;
				}
			}

			k = l;
			p += (o - 1) * t;
		}

		if (m != 0) {
			for (int i6 = 0; i6 < i; i6++) {
				fs[i6] = gs[i6];
			}
		}
	}
}
