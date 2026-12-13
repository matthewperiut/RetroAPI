package com.jcraft.jorbis;

import com.jcraft.jogg.Buffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class Floor1 extends FuncFloor {
	static final int floor1_rangedb = 140;
	static final int VIF_POSIT = 63;
	private static float[] FLOOR_fromdB_LOOKUP = new float[]{
		1.0649863E-7F,
		1.1341951E-7F,
		1.2079015E-7F,
		1.2863978E-7F,
		1.369995E-7F,
		1.459025E-7F,
		1.5538409E-7F,
		1.6548181E-7F,
		1.7623574E-7F,
		1.8768856E-7F,
		1.998856E-7F,
		2.128753E-7F,
		2.2670913E-7F,
		2.4144197E-7F,
		2.5713223E-7F,
		2.7384212E-7F,
		2.9163792E-7F,
		3.1059022E-7F,
		3.307741E-7F,
		3.5226967E-7F,
		3.7516213E-7F,
		3.995423E-7F,
		4.255068E-7F,
		4.5315863E-7F,
		4.8260745E-7F,
		5.1397E-7F,
		5.4737063E-7F,
		5.829419E-7F,
		6.208247E-7F,
		6.611694E-7F,
		7.041359E-7F,
		7.4989464E-7F,
		7.98627E-7F,
		8.505263E-7F,
		9.057983E-7F,
		9.646621E-7F,
		1.0273513E-6F,
		1.0941144E-6F,
		1.1652161E-6F,
		1.2409384E-6F,
		1.3215816E-6F,
		1.4074654E-6F,
		1.4989305E-6F,
		1.5963394E-6F,
		1.7000785E-6F,
		1.8105592E-6F,
		1.9282195E-6F,
		2.053526E-6F,
		2.1869757E-6F,
		2.3290977E-6F,
		2.4804558E-6F,
		2.6416496E-6F,
		2.813319E-6F,
		2.9961443E-6F,
		3.1908505E-6F,
		3.39821E-6F,
		3.619045E-6F,
		3.8542307E-6F,
		4.1047006E-6F,
		4.371447E-6F,
		4.6555283E-6F,
		4.958071E-6F,
		5.280274E-6F,
		5.623416E-6F,
		5.988857E-6F,
		6.3780467E-6F,
		6.7925284E-6F,
		7.2339453E-6F,
		7.704048E-6F,
		8.2047E-6F,
		8.737888E-6F,
		9.305725E-6F,
		9.910464E-6F,
		1.0554501E-5F,
		1.1240392E-5F,
		1.1970856E-5F,
		1.2748789E-5F,
		1.3577278E-5F,
		1.4459606E-5F,
		1.5399271E-5F,
		1.6400005E-5F,
		1.7465769E-5F,
		1.8600793E-5F,
		1.9809577E-5F,
		2.1096914E-5F,
		2.2467912E-5F,
		2.3928002E-5F,
		2.5482977E-5F,
		2.7139005E-5F,
		2.890265E-5F,
		3.078091E-5F,
		3.2781227E-5F,
		3.4911533E-5F,
		3.718028E-5F,
		3.9596467E-5F,
		4.2169668E-5F,
		4.491009E-5F,
		4.7828602E-5F,
		5.0936775E-5F,
		5.424693E-5F,
		5.7772202E-5F,
		6.152657E-5F,
		6.552491E-5F,
		6.9783084E-5F,
		7.4317984E-5F,
		7.914758E-5F,
		8.429104E-5F,
		8.976875E-5F,
		9.560242E-5F,
		1.0181521E-4F,
		1.0843174E-4F,
		1.1547824E-4F,
		1.2298267E-4F,
		1.3097477E-4F,
		1.3948625E-4F,
		1.4855085E-4F,
		1.5820454E-4F,
		1.6848555E-4F,
		1.7943469E-4F,
		1.9109536E-4F,
		2.0351382E-4F,
		2.167393E-4F,
		2.3082423E-4F,
		2.4582449E-4F,
		2.6179955E-4F,
		2.7881275E-4F,
		2.9693157E-4F,
		3.1622787E-4F,
		3.3677815E-4F,
		3.5866388E-4F,
		3.8197188E-4F,
		4.0679457E-4F,
		4.3323037E-4F,
		4.613841E-4F,
		4.913675E-4F,
		5.2329927E-4F,
		5.573062E-4F,
		5.935231E-4F,
		6.320936E-4F,
		6.731706E-4F,
		7.16917E-4F,
		7.635063E-4F,
		8.1312325E-4F,
		8.6596457E-4F,
		9.2223985E-4F,
		9.821722E-4F,
		0.0010459992F,
		0.0011139743F,
		0.0011863665F,
		0.0012634633F,
		0.0013455702F,
		0.0014330129F,
		0.0015261382F,
		0.0016253153F,
		0.0017309374F,
		0.0018434235F,
		0.0019632196F,
		0.0020908006F,
		0.0022266726F,
		0.0023713743F,
		0.0025254795F,
		0.0026895993F,
		0.0028643848F,
		0.0030505287F,
		0.003248769F,
		0.0034598925F,
		0.0036847359F,
		0.0039241905F,
		0.0041792067F,
		0.004450795F,
		0.004740033F,
		0.005048067F,
		0.0053761187F,
		0.005725489F,
		0.0060975635F,
		0.0064938175F,
		0.0069158226F,
		0.0073652514F,
		0.007843887F,
		0.008353627F,
		0.008896492F,
		0.009474637F,
		0.010090352F,
		0.01074608F,
		0.011444421F,
		0.012188144F,
		0.012980198F,
		0.013823725F,
		0.014722068F,
		0.015678791F,
		0.016697686F,
		0.017782796F,
		0.018938422F,
		0.020169148F,
		0.021479854F,
		0.022875736F,
		0.02436233F,
		0.025945531F,
		0.027631618F,
		0.029427277F,
		0.031339627F,
		0.03337625F,
		0.035545226F,
		0.037855156F,
		0.0403152F,
		0.042935107F,
		0.045725275F,
		0.048696756F,
		0.05186135F,
		0.05523159F,
		0.05882085F,
		0.062643364F,
		0.06671428F,
		0.07104975F,
		0.075666964F,
		0.08058423F,
		0.08582105F,
		0.09139818F,
		0.097337745F,
		0.1036633F,
		0.11039993F,
		0.11757434F,
		0.12521498F,
		0.13335215F,
		0.14201812F,
		0.15124726F,
		0.16107617F,
		0.1715438F,
		0.18269168F,
		0.19456401F,
		0.20720787F,
		0.22067343F,
		0.23501402F,
		0.25028655F,
		0.26655158F,
		0.28387362F,
		0.3023213F,
		0.32196787F,
		0.34289113F,
		0.36517414F,
		0.3889052F,
		0.41417846F,
		0.44109413F,
		0.4697589F,
		0.50028646F,
		0.53279793F,
		0.5674221F,
		0.6042964F,
		0.64356697F,
		0.6853896F,
		0.72993004F,
		0.777365F,
		0.8278826F,
		0.88168305F,
		0.9389798F,
		1.0F
	};

	@Override
	void pack(Object object, Buffer buffer) {
		Floor1.InfoFloor1 infoFloor1 = (Floor1.InfoFloor1)object;
		int i = 0;
		int k = infoFloor1.postlist[1];
		int l = -1;
		buffer.write(infoFloor1.partitions, 5);

		for (int m = 0; m < infoFloor1.partitions; m++) {
			buffer.write(infoFloor1.partitionclass[m], 4);
			if (l < infoFloor1.partitionclass[m]) {
				l = infoFloor1.partitionclass[m];
			}
		}

		for (int var10 = 0; var10 < l + 1; var10++) {
			buffer.write(infoFloor1.class_dim[var10] - 1, 3);
			buffer.write(infoFloor1.class_subs[var10], 2);
			if (infoFloor1.class_subs[var10] != 0) {
				buffer.write(infoFloor1.class_book[var10], 8);
			}

			for (int n = 0; n < 1 << infoFloor1.class_subs[var10]; n++) {
				buffer.write(infoFloor1.class_subbook[var10][n] + 1, 8);
			}
		}

		buffer.write(infoFloor1.mult - 1, 2);
		buffer.write(Util.ilog2(k), 4);
		int j = Util.ilog2(k);
		int var11 = 0;
		int o = 0;

		while (var11 < infoFloor1.partitions) {
			for (i += infoFloor1.class_dim[infoFloor1.partitionclass[var11]]; o < i; o++) {
				buffer.write(infoFloor1.postlist[o + 2], j);
			}

			var11++;
		}
	}

	@Override
	Object unpack(Info info, Buffer buffer) {
		int i = 0;
		int j = -1;
		Floor1.InfoFloor1 infoFloor1 = new Floor1.InfoFloor1();
		infoFloor1.partitions = buffer.read(5);

		for (int l = 0; l < infoFloor1.partitions; l++) {
			infoFloor1.partitionclass[l] = buffer.read(4);
			if (j < infoFloor1.partitionclass[l]) {
				j = infoFloor1.partitionclass[l];
			}
		}

		for (int var10 = 0; var10 < j + 1; var10++) {
			infoFloor1.class_dim[var10] = buffer.read(3) + 1;
			infoFloor1.class_subs[var10] = buffer.read(2);
			if (infoFloor1.class_subs[var10] < 0) {
				infoFloor1.free();
				return null;
			}

			if (infoFloor1.class_subs[var10] != 0) {
				infoFloor1.class_book[var10] = buffer.read(8);
			}

			if (infoFloor1.class_book[var10] < 0 || infoFloor1.class_book[var10] >= info.books) {
				infoFloor1.free();
				return null;
			}

			for (int m = 0; m < 1 << infoFloor1.class_subs[var10]; m++) {
				infoFloor1.class_subbook[var10][m] = buffer.read(8) - 1;
				if (infoFloor1.class_subbook[var10][m] < -1 || infoFloor1.class_subbook[var10][m] >= info.books) {
					infoFloor1.free();
					return null;
				}
			}
		}

		infoFloor1.mult = buffer.read(2) + 1;
		int k = buffer.read(4);
		int var11 = 0;
		int n = 0;

		while (var11 < infoFloor1.partitions) {
			for (i += infoFloor1.class_dim[infoFloor1.partitionclass[var11]]; n < i; n++) {
				int o = infoFloor1.postlist[n + 2] = buffer.read(k);
				if (o < 0 || o >= 1 << k) {
					infoFloor1.free();
					return null;
				}
			}

			var11++;
		}

		infoFloor1.postlist[0] = 0;
		infoFloor1.postlist[1] = 1 << k;
		return infoFloor1;
	}

	@Override
	Object look(DspState dspState, InfoMode infoMode, Object object) {
		int i = 0;
		int[] is = new int[65];
		Floor1.InfoFloor1 infoFloor1 = (Floor1.InfoFloor1)object;
		Floor1.LookFloor1 lookFloor1 = new Floor1.LookFloor1();
		lookFloor1.vi = infoFloor1;
		lookFloor1.n = infoFloor1.postlist[1];

		for (int j = 0; j < infoFloor1.partitions; j++) {
			i += infoFloor1.class_dim[infoFloor1.partitionclass[j]];
		}

		i += 2;
		lookFloor1.posts = i;
		int var18 = 0;

		while (var18 < i) {
			is[var18] = var18++;
		}

		for (int k = 0; k < i - 1; k++) {
			for (int l = k; l < i; l++) {
				if (infoFloor1.postlist[is[k]] > infoFloor1.postlist[is[l]]) {
					var18 = is[l];
					is[l] = is[k];
					is[k] = var18;
				}
			}
		}

		for (int var20 = 0; var20 < i; var20++) {
			lookFloor1.forward_index[var20] = is[var20];
		}

		int var21 = 0;

		while (var21 < i) {
			lookFloor1.reverse_index[lookFloor1.forward_index[var21]] = var21++;
		}

		for (int var22 = 0; var22 < i; var22++) {
			lookFloor1.sorted_index[var22] = infoFloor1.postlist[lookFloor1.forward_index[var22]];
		}

		switch (infoFloor1.mult) {
			case 1:
				lookFloor1.quant_q = 256;
				break;
			case 2:
				lookFloor1.quant_q = 128;
				break;
			case 3:
				lookFloor1.quant_q = 86;
				break;
			case 4:
				lookFloor1.quant_q = 64;
				break;
			default:
				lookFloor1.quant_q = -1;
		}

		for (int var23 = 0; var23 < i - 2; var23++) {
			int m = 0;
			int n = 1;
			int o = 0;
			int p = lookFloor1.n;
			int q = infoFloor1.postlist[var23 + 2];

			for (int r = 0; r < var23 + 2; r++) {
				int s = infoFloor1.postlist[r];
				if (s > o && s < q) {
					m = r;
					o = s;
				}

				if (s < p && s > q) {
					n = r;
					p = s;
				}
			}

			lookFloor1.loneighbor[var23] = m;
			lookFloor1.hineighbor[var23] = n;
		}

		return lookFloor1;
	}

	@Override
	void free_info(Object object) {
	}

	@Override
	void free_look(Object object) {
	}

	@Override
	void free_state(Object object) {
	}

	@Override
	int forward(Block block, Object object, float[] fs, float[] gs, Object object2) {
		return 0;
	}

	@Override
	Object inverse1(Block block, Object object, Object object2) {
		// $VF: Couldn't be decompiled
		// Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
		// java.lang.IllegalStateException: No common supertype for ternary expression
		//   at org.jetbrains.java.decompiler.modules.decompiler.exps.FunctionExprent.getExprType(FunctionExprent.java:224)
		//   at org.jetbrains.java.decompiler.modules.decompiler.exps.FunctionExprent.checkExprTypeBounds(FunctionExprent.java:361)
		//   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.checkTypeExpr(VarTypeProcessor.java:156)
		//   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.checkTypeExprent(VarTypeProcessor.java:132)
		//   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.lambda$processVarTypes$2(VarTypeProcessor.java:125)
		//   at org.jetbrains.java.decompiler.modules.decompiler.flow.DirectGraph.iterateExprents(DirectGraph.java:114)
		//   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.processVarTypes(VarTypeProcessor.java:125)
		//   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.calculateVarTypes(VarTypeProcessor.java:44)
		//   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarVersionsProcessor.setVarVersions(VarVersionsProcessor.java:68)
		//   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarProcessor.setVarVersions(VarProcessor.java:47)
		//   at org.jetbrains.java.decompiler.main.rels.MethodProcessor.codeToJava(MethodProcessor.java:241)
		//
		// Bytecode:
		// 000: aload 2
		// 001: checkcast com/jcraft/jorbis/Floor1$LookFloor1
		// 004: astore 4
		// 006: aload 4
		// 008: getfield com/jcraft/jorbis/Floor1$LookFloor1.vi Lcom/jcraft/jorbis/Floor1$InfoFloor1;
		// 00b: astore 5
		// 00d: aload 1
		// 00e: getfield com/jcraft/jorbis/Block.vd Lcom/jcraft/jorbis/DspState;
		// 011: getfield com/jcraft/jorbis/DspState.fullbooks [Lcom/jcraft/jorbis/CodeBook;
		// 014: astore 6
		// 016: aload 1
		// 017: getfield com/jcraft/jorbis/Block.opb Lcom/jcraft/jogg/Buffer;
		// 01a: bipush 1
		// 01b: invokevirtual com/jcraft/jogg/Buffer.read (I)I
		// 01e: bipush 1
		// 01f: if_icmpne 24c
		// 022: aconst_null
		// 023: astore 7
		// 025: aload 3
		// 026: instanceof [I
		// 029: ifeq 035
		// 02c: aload 3
		// 02d: checkcast [I
		// 030: checkcast [I
		// 033: astore 7
		// 035: aload 7
		// 037: ifnull 045
		// 03a: aload 7
		// 03c: arraylength
		// 03d: aload 4
		// 03f: getfield com/jcraft/jorbis/Floor1$LookFloor1.posts I
		// 042: if_icmpge 051
		// 045: aload 4
		// 047: getfield com/jcraft/jorbis/Floor1$LookFloor1.posts I
		// 04a: newarray 10
		// 04c: astore 7
		// 04e: goto 068
		// 051: bipush 0
		// 052: istore 8
		// 054: iload 8
		// 056: aload 7
		// 058: arraylength
		// 059: if_icmpge 068
		// 05c: aload 7
		// 05e: iload 8
		// 060: bipush 0
		// 061: iastore
		// 062: iinc 8 1
		// 065: goto 054
		// 068: aload 7
		// 06a: bipush 0
		// 06b: aload 1
		// 06c: getfield com/jcraft/jorbis/Block.opb Lcom/jcraft/jogg/Buffer;
		// 06f: aload 4
		// 071: getfield com/jcraft/jorbis/Floor1$LookFloor1.quant_q I
		// 074: bipush 1
		// 075: isub
		// 076: invokestatic com/jcraft/jorbis/Util.ilog (I)I
		// 079: invokevirtual com/jcraft/jogg/Buffer.read (I)I
		// 07c: iastore
		// 07d: aload 7
		// 07f: bipush 1
		// 080: aload 1
		// 081: getfield com/jcraft/jorbis/Block.opb Lcom/jcraft/jogg/Buffer;
		// 084: aload 4
		// 086: getfield com/jcraft/jorbis/Floor1$LookFloor1.quant_q I
		// 089: bipush 1
		// 08a: isub
		// 08b: invokestatic com/jcraft/jorbis/Util.ilog (I)I
		// 08e: invokevirtual com/jcraft/jogg/Buffer.read (I)I
		// 091: iastore
		// 092: bipush 0
		// 093: istore 8
		// 095: bipush 2
		// 096: istore 9
		// 098: iload 8
		// 09a: aload 5
		// 09c: getfield com/jcraft/jorbis/Floor1$InfoFloor1.partitions I
		// 09f: if_icmpge 149
		// 0a2: aload 5
		// 0a4: getfield com/jcraft/jorbis/Floor1$InfoFloor1.partitionclass [I
		// 0a7: iload 8
		// 0a9: iaload
		// 0aa: istore 10
		// 0ac: aload 5
		// 0ae: getfield com/jcraft/jorbis/Floor1$InfoFloor1.class_dim [I
		// 0b1: iload 10
		// 0b3: iaload
		// 0b4: istore 11
		// 0b6: aload 5
		// 0b8: getfield com/jcraft/jorbis/Floor1$InfoFloor1.class_subs [I
		// 0bb: iload 10
		// 0bd: iaload
		// 0be: istore 12
		// 0c0: bipush 1
		// 0c1: iload 12
		// 0c3: ishl
		// 0c4: istore 13
		// 0c6: bipush 0
		// 0c7: istore 14
		// 0c9: iload 12
		// 0cb: ifeq 0ea
		// 0ce: aload 6
		// 0d0: aload 5
		// 0d2: getfield com/jcraft/jorbis/Floor1$InfoFloor1.class_book [I
		// 0d5: iload 10
		// 0d7: iaload
		// 0d8: aaload
		// 0d9: aload 1
		// 0da: getfield com/jcraft/jorbis/Block.opb Lcom/jcraft/jogg/Buffer;
		// 0dd: invokevirtual com/jcraft/jorbis/CodeBook.decode (Lcom/jcraft/jogg/Buffer;)I
		// 0e0: istore 14
		// 0e2: iload 14
		// 0e4: bipush -1
		// 0e5: if_icmpne 0ea
		// 0e8: aconst_null
		// 0e9: areturn
		// 0ea: bipush 0
		// 0eb: istore 15
		// 0ed: iload 15
		// 0ef: iload 11
		// 0f1: if_icmpge 13c
		// 0f4: aload 5
		// 0f6: getfield com/jcraft/jorbis/Floor1$InfoFloor1.class_subbook [[I
		// 0f9: iload 10
		// 0fb: aaload
		// 0fc: iload 14
		// 0fe: iload 13
		// 100: bipush 1
		// 101: isub
		// 102: iand
		// 103: iaload
		// 104: istore 16
		// 106: iload 14
		// 108: iload 12
		// 10a: iushr
		// 10b: istore 14
		// 10d: iload 16
		// 10f: iflt 12d
		// 112: aload 7
		// 114: iload 9
		// 116: iload 15
		// 118: iadd
		// 119: aload 6
		// 11b: iload 16
		// 11d: aaload
		// 11e: aload 1
		// 11f: getfield com/jcraft/jorbis/Block.opb Lcom/jcraft/jogg/Buffer;
		// 122: invokevirtual com/jcraft/jorbis/CodeBook.decode (Lcom/jcraft/jogg/Buffer;)I
		// 125: dup_x2
		// 126: iastore
		// 127: bipush -1
		// 128: if_icmpne 136
		// 12b: aconst_null
		// 12c: areturn
		// 12d: aload 7
		// 12f: iload 9
		// 131: iload 15
		// 133: iadd
		// 134: bipush 0
		// 135: iastore
		// 136: iinc 15 1
		// 139: goto 0ed
		// 13c: iload 9
		// 13e: iload 11
		// 140: iadd
		// 141: istore 9
		// 143: iinc 8 1
		// 146: goto 098
		// 149: bipush 2
		// 14a: istore 8
		// 14c: iload 8
		// 14e: aload 4
		// 150: getfield com/jcraft/jorbis/Floor1$LookFloor1.posts I
		// 153: if_icmpge 249
		// 156: aload 5
		// 158: getfield com/jcraft/jorbis/Floor1$InfoFloor1.postlist [I
		// 15b: aload 4
		// 15d: getfield com/jcraft/jorbis/Floor1$LookFloor1.loneighbor [I
		// 160: iload 8
		// 162: bipush 2
		// 163: isub
		// 164: iaload
		// 165: iaload
		// 166: aload 5
		// 168: getfield com/jcraft/jorbis/Floor1$InfoFloor1.postlist [I
		// 16b: aload 4
		// 16d: getfield com/jcraft/jorbis/Floor1$LookFloor1.hineighbor [I
		// 170: iload 8
		// 172: bipush 2
		// 173: isub
		// 174: iaload
		// 175: iaload
		// 176: aload 7
		// 178: aload 4
		// 17a: getfield com/jcraft/jorbis/Floor1$LookFloor1.loneighbor [I
		// 17d: iload 8
		// 17f: bipush 2
		// 180: isub
		// 181: iaload
		// 182: iaload
		// 183: aload 7
		// 185: aload 4
		// 187: getfield com/jcraft/jorbis/Floor1$LookFloor1.hineighbor [I
		// 18a: iload 8
		// 18c: bipush 2
		// 18d: isub
		// 18e: iaload
		// 18f: iaload
		// 190: aload 5
		// 192: getfield com/jcraft/jorbis/Floor1$InfoFloor1.postlist [I
		// 195: iload 8
		// 197: iaload
		// 198: invokestatic com/jcraft/jorbis/Floor1.render_point (IIIII)I
		// 19b: istore 9
		// 19d: aload 4
		// 19f: getfield com/jcraft/jorbis/Floor1$LookFloor1.quant_q I
		// 1a2: iload 9
		// 1a4: isub
		// 1a5: istore 10
		// 1a7: iload 9
		// 1a9: istore 11
		// 1ab: iload 10
		// 1ad: iload 11
		// 1af: if_icmpge 1b7
		// 1b2: iload 10
		// 1b4: goto 1b9
		// 1b7: iload 11
		// 1b9: bipush 1
		// 1ba: ishl
		// 1bb: istore 12
		// 1bd: aload 7
		// 1bf: iload 8
		// 1c1: iaload
		// 1c2: istore 13
		// 1c4: iload 13
		// 1c6: ifeq 239
		// 1c9: iload 13
		// 1cb: iload 12
		// 1cd: if_icmplt 1ed
		// 1d0: iload 10
		// 1d2: iload 11
		// 1d4: if_icmple 1e1
		// 1d7: iload 13
		// 1d9: iload 11
		// 1db: isub
		// 1dc: istore 13
		// 1de: goto 206
		// 1e1: bipush -1
		// 1e2: iload 13
		// 1e4: iload 10
		// 1e6: isub
		// 1e7: isub
		// 1e8: istore 13
		// 1ea: goto 206
		// 1ed: iload 13
		// 1ef: bipush 1
		// 1f0: iand
		// 1f1: ifeq 200
		// 1f4: iload 13
		// 1f6: bipush 1
		// 1f7: iadd
		// 1f8: bipush 1
		// 1f9: iushr
		// 1fa: ineg
		// 1fb: istore 13
		// 1fd: goto 206
		// 200: iload 13
		// 202: bipush 1
		// 203: ishr
		// 204: istore 13
		// 206: aload 7
		// 208: iload 8
		// 20a: iload 13
		// 20c: iload 9
		// 20e: iadd
		// 20f: iastore
		// 210: aload 7
		// 212: aload 4
		// 214: getfield com/jcraft/jorbis/Floor1$LookFloor1.loneighbor [I
		// 217: iload 8
		// 219: bipush 2
		// 21a: isub
		// 21b: iaload
		// 21c: dup2
		// 21d: iaload
		// 21e: sipush 32767
		// 221: iand
		// 222: iastore
		// 223: aload 7
		// 225: aload 4
		// 227: getfield com/jcraft/jorbis/Floor1$LookFloor1.hineighbor [I
		// 22a: iload 8
		// 22c: bipush 2
		// 22d: isub
		// 22e: iaload
		// 22f: dup2
		// 230: iaload
		// 231: sipush 32767
		// 234: iand
		// 235: iastore
		// 236: goto 243
		// 239: aload 7
		// 23b: iload 8
		// 23d: iload 9
		// 23f: ldc 32768
		// 241: ior
		// 242: iastore
		// 243: iinc 8 1
		// 246: goto 14c
		// 249: aload 7
		// 24b: areturn
		// 24c: aconst_null
		// 24d: areturn
	}

	private static int render_point(int i, int j, int k, int l, int m) {
		k &= 32767;
		l &= 32767;
		int i5 = l - k;
		int j6 = j - i;
		int k7 = Math.abs(i5);
		int l8 = k7 * (m - i);
		int m9 = l8 / j6;
		return i5 < 0 ? k - m9 : k + m9;
	}

	@Override
	int inverse2(Block block, Object object, Object object2, float[] fs) {
		Floor1.LookFloor1 lookFloor1 = (Floor1.LookFloor1)object;
		Floor1.InfoFloor1 infoFloor1 = lookFloor1.vi;
		int i = block.vd.vi.blocksizes[block.mode] / 2;
		if (object2 != null) {
			int[] is = (int[])object2;
			int k = 0;
			int l = 0;
			int m = is[0] * infoFloor1.mult;

			for (int n = 1; n < lookFloor1.posts; n++) {
				int o = lookFloor1.forward_index[n];
				int p = is[o] & 32767;
				if (p == is[o]) {
					p *= infoFloor1.mult;
					k = infoFloor1.postlist[o];
					render_line(l, k, m, p, fs);
					l = k;
					m = p;
				}
			}

			for (int var16 = k; var16 < i; var16++) {
				fs[var16] *= fs[var16 - 1];
			}

			return 1;
		} else {
			for (int j = 0; j < i; j++) {
				fs[j] = 0.0F;
			}

			return 0;
		}
	}

	private static void render_line(int i, int j, int k, int l, float[] fs) {
		int i5 = l - k;
		int j6 = j - i;
		int k7 = Math.abs(i5);
		int l8 = i5 / j6;
		int m = i5 < 0 ? l8 - 1 : l8 + 1;
		int n = i;
		int o = k;
		int p = 0;
		k7 -= Math.abs(l8 * j6);

		for (fs[n] *= FLOOR_fromdB_LOOKUP[o]; ++n < j; fs[n] *= FLOOR_fromdB_LOOKUP[o]) {
			p += k7;
			if (p >= j6) {
				p -= j6;
				o += m;
			} else {
				o += l8;
			}
		}
	}

	@Environment(EnvType.CLIENT)
	class EchstateFloor1 {
		int[] codewords;
		float[] curve;
		long frameno;
		long codes;
	}

	@Environment(EnvType.CLIENT)
	class InfoFloor1 {
		static final int VIF_POSIT = 63;
		static final int VIF_CLASS = 16;
		static final int VIF_PARTS = 31;
		int partitions;
		int[] partitionclass = new int[31];
		int[] class_dim = new int[16];
		int[] class_subs = new int[16];
		int[] class_book = new int[16];
		int[][] class_subbook = new int[16][];
		int mult;
		int[] postlist = new int[65];
		float maxover;
		float maxunder;
		float maxerr;
		int twofitminsize;
		int twofitminused;
		int twofitweight;
		float twofitatten;
		int unusedminsize;
		int unusedmin_n;
		int n;

		InfoFloor1() {
			for (int i = 0; i < this.class_subbook.length; i++) {
				this.class_subbook[i] = new int[8];
			}
		}

		void free() {
			this.partitionclass = null;
			this.class_dim = null;
			this.class_subs = null;
			this.class_book = null;
			this.class_subbook = (int[][])null;
			this.postlist = null;
		}

		Object copy_info() {
			Floor1.InfoFloor1 infoFloor11 = this;
			Floor1.InfoFloor1 infoFloor12 = Floor1.this.new InfoFloor1();
			infoFloor12.partitions = infoFloor11.partitions;
			System.arraycopy(infoFloor11.partitionclass, 0, infoFloor12.partitionclass, 0, 31);
			System.arraycopy(infoFloor11.class_dim, 0, infoFloor12.class_dim, 0, 16);
			System.arraycopy(infoFloor11.class_subs, 0, infoFloor12.class_subs, 0, 16);
			System.arraycopy(infoFloor11.class_book, 0, infoFloor12.class_book, 0, 16);

			for (int i = 0; i < 16; i++) {
				System.arraycopy(infoFloor11.class_subbook[i], 0, infoFloor12.class_subbook[i], 0, 8);
			}

			infoFloor12.mult = infoFloor11.mult;
			System.arraycopy(infoFloor11.postlist, 0, infoFloor12.postlist, 0, 65);
			infoFloor12.maxover = infoFloor11.maxover;
			infoFloor12.maxunder = infoFloor11.maxunder;
			infoFloor12.maxerr = infoFloor11.maxerr;
			infoFloor12.twofitminsize = infoFloor11.twofitminsize;
			infoFloor12.twofitminused = infoFloor11.twofitminused;
			infoFloor12.twofitweight = infoFloor11.twofitweight;
			infoFloor12.twofitatten = infoFloor11.twofitatten;
			infoFloor12.unusedminsize = infoFloor11.unusedminsize;
			infoFloor12.unusedmin_n = infoFloor11.unusedmin_n;
			infoFloor12.n = infoFloor11.n;
			return infoFloor12;
		}
	}

	@Environment(EnvType.CLIENT)
	class LookFloor1 {
		static final int VIF_POSIT = 63;
		int[] sorted_index = new int[65];
		int[] forward_index = new int[65];
		int[] reverse_index = new int[65];
		int[] hineighbor = new int[63];
		int[] loneighbor = new int[63];
		int posts;
		int n;
		int quant_q;
		Floor1.InfoFloor1 vi;
		int phrasebits;
		int postbits;
		int frames;

		void free() {
			this.sorted_index = null;
			this.forward_index = null;
			this.reverse_index = null;
			this.hineighbor = null;
			this.loneighbor = null;
		}
	}

	@Environment(EnvType.CLIENT)
	class Lsfit_acc {
		long x0;
		long x1;
		long xa;
		long ya;
		long x2a;
		long y2a;
		long xya;
		long n;
		long an;
		long un;
		long edgey0;
		long edgey1;
	}
}
