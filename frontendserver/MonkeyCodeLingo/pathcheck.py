import json

def check_path_success(start, target, obstacles, answers, debug=False):
    # 【修正 1】：強制將障礙物座標轉為 int，避免 JSON 傳來的字串導致比對失敗
    obs_set = {(int(obs['x']), int(obs['y'])) for obs in obstacles}
    
    # 【修正 2】：強制全部轉大寫並去除空白，消除大小寫或前端隱藏字元造成的靜默錯誤
    cleaned_answers = [cmd.strip().upper() for cmd in answers if cmd.strip()]
    
    if debug:
        print(f"🔍 [除錯] 實際接收並將執行的指令陣列共有 {len(cleaned_answers)} 步: {cleaned_answers}")
    
    func_body = []
    main_program = []
    in_func = False
    
    for cmd in cleaned_answers:
        if cmd == 'FUNCTION_START':
            in_func = True
        elif cmd == 'FUNCTION_END':
            in_func = False
        else:
            if in_func:
                func_body.append(cmd)
            else:
                main_program.append(cmd)

    # 【修正 3】：起點與終點座標強制轉為 int
    state = {
        'x': int(start['x']),
        'y': int(start['y']),
        'last_dx': 0, 
        'last_dy': 0  
    }
    
    target_x = int(target['x'])
    target_y = int(target['y'])
    
    # 用來記錄移動軌跡的陣列
    path_history = []
    # 記錄起點
    path_history.append({"x": state['x'], "y": state['y']})

    if debug:
        print(f"🚩 [起點]: ({state['x']}, {state['y']}) | 🎯 [終點]: ({target_x}, {target_y})")
        print(f"🧱 [障礙物]: {obs_set}")
        print("-" * 30)

    def execute_commands(cmds, depth_prefix=""):
        i = 0
        while i < len(cmds):
            cmd = cmds[i]
            print("execute command: "+cmd)
            # --- 基本移動指令 ---
            if cmd in ['UP', 'DOWN', 'LEFT', 'RIGHT']:
                if cmd == 'UP':      dx, dy = 0, -1
                elif cmd == 'DOWN':  dx, dy = 0, 1
                elif cmd == 'LEFT':  dx, dy = -1, 0
                elif cmd == 'RIGHT': dx, dy = 1, 0

                state['last_dx'], state['last_dy'] = dx, dy
                state['x'] += dx
                state['y'] += dy
                
                # 記錄軌跡
                path_history.append({"x": state['x'], "y": state['y']})

                if debug:
                    print(f"{depth_prefix}執行 {cmd:<10} -> 移動至 ({state['x']}, {state['y']})")

                if (state['x'], state['y']) in obs_set:
                    if debug: print(f"💥 撞到障礙物於 ({state['x']}, {state['y']})！")
                    return False 

            # --- IF_ELSE 條件指令 ---
            elif cmd == 'IF_ELSE':
                dx, dy = state['last_dx'], state['last_dy']
                if dx == 0 and dy == 0:
                    if debug: print(f"{depth_prefix}執行 IF_ELSE    -> 沒有前一步方向，原地不動")
                else:
                    next_x = state['x'] + dx
                    next_y = state['y'] + dy
                    
                    if (next_x, next_y) in obs_set:
                        state['x'] += 2 * dx
                        state['y'] += 2 * dy
                        if debug:
                            print(f"{depth_prefix}執行 IF_ELSE    -> 偵測前方 ({next_x}, {next_y}) 有障礙物，跳躍至 ({state['x']}, {state['y']})")
                    else:
                        state['x'] = next_x
                        state['y'] = next_y
                        if debug:
                            print(f"{depth_prefix}執行 IF_ELSE    -> 前方安全，正常移動至 ({state['x']}, {state['y']})")
                    
                    # 記錄軌跡
                    path_history.append({"x": state['x'], "y": state['y']})
                    
                    if (state['x'], state['y']) in obs_set:
                        if debug: print(f"💥 落地點是障礙物於 ({state['x']}, {state['y']})！")
                        return False

            # --- 呼叫函式 ---
            elif cmd == 'CALL_FUNCTION':
                if debug: print(f"{depth_prefix}呼叫 CALL_FUNCTION")
                if not execute_commands(func_body, depth_prefix + "  "):
                    return False

            # --- 處理迴圈 ---
            elif cmd.startswith('LOOP_START_'):
                iterations = int(cmd.split('_')[-1])
                
                loop_body = []
                nested = 1
                i += 1
                while i < len(cmds):
                    if cmds[i].startswith('LOOP_START_'):
                        nested += 1
                    elif cmds[i] == 'LOOP_END':
                        nested -= 1
                        if nested == 0:
                            break
                    loop_body.append(cmds[i])
                    i += 1
                
                if debug: print(f"{depth_prefix}進入迴圈 (執行 {iterations} 次):")
                for loop_idx in range(iterations):
                    if debug: print(f"{depth_prefix}  [第 {loop_idx+1} 圈]")
                    if not execute_commands(loop_body, depth_prefix + "    "):
                        return False
            
            # 【修正 4】：攔截所有無法辨識的指令，防止靜默跳過
            else:
                print(f"🚨 [致命錯誤] 收到無法辨識的指令：'{cmd}' (ASCII: {[ord(c) for c in cmd]})")
                return False
            
            i += 1
        return True

    # 執行主程式
    success = execute_commands(main_program)

    # 判斷結果：過程中沒撞牆，且最後停在 target 上
    is_target_reached = success and (state['x'] == target_x and state['y'] == target_y)
    
    if debug:
        print("-" * 30)
        if is_target_reached:
            print(f"✅ 成功：最終停在目標 ({state['x']}, {state['y']})")
        else:
            print(f"❌ 失敗：過程中撞牆或最終停在 ({state['x']}, {state['y']})")
            
    # 回傳 JSON 物件格式 (Dictionary)
    return {
        "correct": is_target_reached,
        "path": path_history
    }