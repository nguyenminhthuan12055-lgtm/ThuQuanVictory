import { useEffect, useState } from "react";
import { api } from "../api.js";
import { Err, Msg } from "../components/Alert.jsx";

// Lấy 3 chữ cái đầu của tên, bỏ dấu tiếng Việt, in hoa
const codeOf = (name) =>
  name
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/đ/g, "d")
    .replace(/Đ/g, "D")
    .replace(/[^A-Za-z]/g, "")
    .slice(0, 3)
    .toUpperCase();

// Dùng chung cho Thể loại sách (kind="categories") và Nhà cung cấp (kind="suppliers")
export default function Catalog({ kind }) {
  const isCat = kind === "categories";
  const [items, setItems] = useState([]);
  const [names, setNames] = useState({});
  const [name, setName] = useState("");
  const [prefix, setPrefix] = useState("");
  const [msg, setMsg] = useState("");
  const [err, setErr] = useState("");

  const load = () =>
    api("/" + kind)
      .then((r) => {
        setItems(r);
        setNames(Object.fromEntries(r.map((i) => [i.id, i.name])));
      })
      .catch((e) => setErr(e.message));
  useEffect(() => {
    setMsg("");
    setErr("");
    load(); /* eslint-disable-next-line */
  }, [kind]);

  const run = async (fn, ok) => {
    setMsg("");
    setErr("");
    try {
      await fn();
      setMsg(ok);
      load();
    } catch (e) {
      setErr(e.message);
    }
  };

  return (
    <>
      <h1>{isCat ? "Thể loại sách" : "Nhà cung cấp"}</h1>
      <Msg text={msg} />
      <Err text={err} />
      <form
        className="card row"
        onSubmit={(e) => {
          e.preventDefault();
          run(async () => {
            await api("/" + kind, { method: "POST", body: { name, prefix } });
            setName("");
            setPrefix("");
          }, "Đã thêm");
        }}
      >
        <div>
          <label>{isCat ? "Tên thể loại mới" : "Tên nhà cung cấp mới"}</label>
          <input
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
          />
        </div>
        {!isCat && (
          <div>
            <label>Mã nhà cung cấp</label>
            <input
              value={prefix}
              onChange={(e) => setPrefix(e.target.value)}
              placeholder="VD: FH"
              style={{ width: 90 }}
            />
          </div>
        )}
        <div>
          <button className="btn p" type="submit">
            + Thêm
          </button>
        </div>
      </form>
      <table className="t">
        <thead>
          <tr>
            <th>{isCat ? "Mã loại sách" : "Mã nhà cung cấp"}</th>
            <th>Tên</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          {items.map((i, idx) => (
            <tr key={i.id}>
              <td>{isCat ? codeOf(i.name) : i.prefix}</td>
              <td>
                <div style={{ display: "flex", gap: 6 }}>
                  <input
                    style={{ width: 320 }}
                    value={names[i.id] ?? ""}
                    onChange={(e) =>
                      setNames({ ...names, [i.id]: e.target.value })
                    }
                  />
                  <button
                    className="btn sm"
                    onClick={() =>
                      run(
                        () =>
                          api(`/${kind}/${i.id}`, {
                            method: "PUT",
                            body: { name: names[i.id] },
                          }),
                        "Đã cập nhật",
                      )
                    }
                  >
                    Lưu tên
                  </button>
                </div>
              </td>
              <td className="r">
                {i.used ? (
                  <span className="muted">Đang có sách</span>
                ) : (
                  <button
                    className="btn sm d"
                    onClick={() =>
                      window.confirm("Xóa mục này?") &&
                      run(
                        () => api(`/${kind}/${i.id}`, { method: "DELETE" }),
                        "Đã xóa",
                      )
                    }
                  >
                    Xóa
                  </button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </>
  );
}
